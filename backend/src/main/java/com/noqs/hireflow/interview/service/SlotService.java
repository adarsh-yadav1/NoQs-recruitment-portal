package com.noqs.hireflow.interview.service;

import com.noqs.hireflow.common.exception.ApiException;
import com.noqs.hireflow.common.security.CurrentUser;
import com.noqs.hireflow.interview.dto.CreateSlotsRequest;
import com.noqs.hireflow.interview.dto.CreateSlotsResponse;
import com.noqs.hireflow.interview.dto.SlotResponse;
import com.noqs.hireflow.interview.entity.Assignment;
import com.noqs.hireflow.interview.entity.Interview;
import com.noqs.hireflow.interview.entity.InterviewStatus;
import com.noqs.hireflow.interview.entity.Slot;
import com.noqs.hireflow.interview.entity.SlotStatus;
import com.noqs.hireflow.interview.repository.AssignmentRepository;
import com.noqs.hireflow.interview.repository.InterviewRepository;
import com.noqs.hireflow.interview.repository.SlotRepository;
import com.noqs.hireflow.interviewer.service.InterviewerService;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SlotService {

    private static final Set<Integer> ALLOWED_DURATIONS = Set.of(15, 30, 45, 60);

    private final SlotRepository slotRepository;
    private final AssignmentRepository assignmentRepository;
    private final InterviewRepository interviewRepository;
    private final InterviewerService interviewerService;
    private final CrossModuleGateway crossModuleGateway;

    public SlotService(
            SlotRepository slotRepository,
            AssignmentRepository assignmentRepository,
            InterviewRepository interviewRepository,
            InterviewerService interviewerService,
            CrossModuleGateway crossModuleGateway) {
        this.slotRepository = slotRepository;
        this.assignmentRepository = assignmentRepository;
        this.interviewRepository = interviewRepository;
        this.interviewerService = interviewerService;
        this.crossModuleGateway = crossModuleGateway;
    }

    @Transactional
    public CreateSlotsResponse createSlots(CurrentUser caller, CreateSlotsRequest request) {
        UUID interviewerId = interviewerService.requireProfileIdForUser(caller.id());
        int durationMinutes = request.durationMinutes();
        if (!ALLOWED_DURATIONS.contains(durationMinutes)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "durationMinutes must be one of 15, 30, 45 or 60");
        }

        Duration slotLength = Duration.ofMinutes(durationMinutes);
        Instant now = Instant.now();
        List<SlotCandidate> candidates = new ArrayList<>();

        for (CreateSlotsRequest.SlotWindow window : request.windows()) {
            if (!window.endAt().isAfter(window.startAt())) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "VALIDATION_FAILED",
                        "Each window must have endAt after startAt");
            }
            if (window.startAt().isBefore(now)) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "VALIDATION_FAILED",
                        "Slots cannot be created in the past");
            }

            Instant cursor = window.startAt();
            int producedFromWindow = 0;
            while (!cursor.plus(slotLength).isAfter(window.endAt())) {
                candidates.add(new SlotCandidate(cursor, cursor.plus(slotLength)));
                cursor = cursor.plus(slotLength);
                producedFromWindow++;
            }
            if (producedFromWindow == 0) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "VALIDATION_FAILED",
                        "Window is shorter than durationMinutes (" + durationMinutes + ")");
            }
        }

        // Detect overlaps within the request batch itself.
        candidates.sort(Comparator.comparing(SlotCandidate::startAt));
        for (int i = 1; i < candidates.size(); i++) {
            if (candidates.get(i).startAt().isBefore(candidates.get(i - 1).endAt())) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "SLOT_OVERLAP",
                        "Requested slot windows overlap with each other");
            }
        }

        // Detect overlaps against persisted non-removed slots.
        for (SlotCandidate candidate : candidates) {
            if (slotRepository.existsOverlapping(interviewerId, candidate.startAt(), candidate.endAt())) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "SLOT_OVERLAP",
                        "Slot overlaps with an existing slot (" + candidate.startAt() + " - " + candidate.endAt() + ")");
            }
        }

        List<Slot> toSave = candidates.stream()
                .map(c -> new Slot(interviewerId, c.startAt(), c.endAt(), SlotStatus.OPEN))
                .toList();
        List<Slot> saved = slotRepository.saveAllAndFlush(toSave);
        List<SlotResponse> responses = saved.stream().map(SlotResponse::from).toList();
        return new CreateSlotsResponse(responses.size(), responses);
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> listSlots(CurrentUser caller, Instant from, Instant to, UUID requestedInterviewerId) {
        UUID effectiveInterviewerId;
        if (caller.isAdmin()) {
            effectiveInterviewerId = requestedInterviewerId;
        } else if (caller.isInterviewer()) {
            UUID ownProfileId = interviewerService.requireProfileIdForUser(caller.id());
            if (requestedInterviewerId != null && !requestedInterviewerId.equals(ownProfileId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Cannot view another interviewer's slots");
            }
            effectiveInterviewerId = ownProfileId;
        } else {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Candidates must use /api/applications/{id}/slots");
        }

        if (from != null && to != null && to.isBefore(from)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "'to' must not be before 'from'");
        }

        return slotRepository.findVisibleSlots(effectiveInterviewerId, from, to).stream()
                .map(SlotResponse::from)
                .toList();
    }

    @Transactional
    public void deleteSlot(CurrentUser caller, UUID slotId) {
        UUID ownProfileId = interviewerService.requireProfileIdForUser(caller.id());
        Slot slot = slotRepository.findByIdForUpdate(slotId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Slot not found"));

        if (!slot.getInterviewerId().equals(ownProfileId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Cannot delete another interviewer's slot");
        }
        if (slot.getStatus() == SlotStatus.BOOKED) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SLOT_BOOKED",
                    "Booked slot cannot be deleted until the interview is rescheduled or cancelled");
        }
        if (slot.getStatus() == SlotStatus.REMOVED) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Slot not found");
        }

        slot.setStatus(SlotStatus.REMOVED);
        slotRepository.save(slot);
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> listAvailableSlotsForApplication(CurrentUser caller, UUID applicationId) {
        CrossModuleGateway.ApplicationSummary app = crossModuleGateway.findApplication(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Application not found"));

        if (!app.candidateUserId().equals(caller.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can only view slots for your own application");
        }

        List<Assignment> assignments = assignmentRepository.findByApplicationIdOrderByRoundNoAscCreatedAtAsc(applicationId);
        if (assignments.isEmpty()) {
            return List.of();
        }

        Integer currentRound = resolveCurrentOpenRound(applicationId, assignments);
        if (currentRound == null) {
            return List.of();
        }

        Set<UUID> interviewerIds = assignments.stream()
                .filter(a -> a.getRoundNo() == currentRound)
                .map(Assignment::getInterviewerId)
                .collect(Collectors.toSet());

        if (interviewerIds.isEmpty()) {
            return List.of();
        }

        return slotRepository.findAvailableForInterviewers(interviewerIds, SlotStatus.OPEN, Instant.now()).stream()
                .map(SlotResponse::from)
                .toList();
    }

    /**
     * Picks the lowest assigned round that does not yet have a SCHEDULED or COMPLETED interview.
     */
    public Integer resolveCurrentOpenRound(UUID applicationId, List<Assignment> assignments) {
        Map<Integer, List<Assignment>> byRound = assignments.stream()
                .collect(Collectors.groupingBy(Assignment::getRoundNo, LinkedHashMap::new, Collectors.toList()));

        List<Interview> existingInterviews = interviewRepository.findByApplicationIdOrderByRoundNoAscCreatedAtAsc(applicationId);
        Set<Integer> occupiedOrCompletedRounds = existingInterviews.stream()
                .filter(i -> i.getStatus() == InterviewStatus.SCHEDULED || i.getStatus() == InterviewStatus.COMPLETED)
                .map(Interview::getRoundNo)
                .collect(Collectors.toSet());

        return byRound.keySet().stream()
                .sorted()
                .filter(round -> !occupiedOrCompletedRounds.contains(round))
                .findFirst()
                .orElse(null);
    }

    private record SlotCandidate(Instant startAt, Instant endAt) {
    }
}
