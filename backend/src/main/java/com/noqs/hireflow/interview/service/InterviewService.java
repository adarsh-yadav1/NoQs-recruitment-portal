package com.noqs.hireflow.interview.service;

import com.noqs.hireflow.common.api.PageResponse;
import com.noqs.hireflow.common.exception.ApiException;
import com.noqs.hireflow.common.security.CurrentUser;
import com.noqs.hireflow.interview.dto.BookInterviewRequest;
import com.noqs.hireflow.interview.dto.CancelInterviewRequest;
import com.noqs.hireflow.interview.dto.InterviewResponse;
import com.noqs.hireflow.interview.dto.RescheduleInterviewRequest;
import com.noqs.hireflow.interview.dto.UpdateInterviewRequest;
import com.noqs.hireflow.interview.entity.Assignment;
import com.noqs.hireflow.interview.entity.Interview;
import com.noqs.hireflow.interview.entity.InterviewStatus;
import com.noqs.hireflow.interview.entity.Slot;
import com.noqs.hireflow.interview.entity.SlotStatus;
import com.noqs.hireflow.interview.repository.AssignmentRepository;
import com.noqs.hireflow.interview.repository.InterviewRepository;
import com.noqs.hireflow.interview.repository.SlotRepository;
import com.noqs.hireflow.interviewer.service.InterviewerService;
import java.net.URI;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InterviewService {

    private static final Duration CANDIDATE_POLICY_CUTOFF = Duration.ofHours(24);
    private static final int MAX_CANDIDATE_RESCHEDULES = 2;
    private static final Set<String> BOOKABLE_APPLICATION_STATUSES =
            Set.of("SHORTLISTED", "INTERVIEW_COMPLETED");

    private final InterviewRepository interviewRepository;
    private final SlotRepository slotRepository;
    private final AssignmentRepository assignmentRepository;
    private final InterviewerService interviewerService;
    private final CrossModuleGateway crossModuleGateway;
    private final JdbcClient jdbcClient;

    public InterviewService(
            InterviewRepository interviewRepository,
            SlotRepository slotRepository,
            AssignmentRepository assignmentRepository,
            InterviewerService interviewerService,
            CrossModuleGateway crossModuleGateway,
            JdbcClient jdbcClient) {
        this.interviewRepository = interviewRepository;
        this.slotRepository = slotRepository;
        this.assignmentRepository = assignmentRepository;
        this.interviewerService = interviewerService;
        this.crossModuleGateway = crossModuleGateway;
        this.jdbcClient = jdbcClient;
    }

    @Transactional
    public InterviewResponse book(CurrentUser candidate, BookInterviewRequest request) {
        CrossModuleGateway.ApplicationSummary app = crossModuleGateway.findApplication(request.applicationId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Application not found"));

        if (!app.candidateUserId().equals(candidate.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can only book an interview for your own application");
        }
        if (!BOOKABLE_APPLICATION_STATUSES.contains(app.status())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "INVALID_TRANSITION",
                    "Application must be shortlisted (or completed previous round) before booking an interview");
        }

        Slot slot = slotRepository.findByIdForUpdate(request.slotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Slot not found"));

        if (slot.getStatus() != SlotStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "SLOT_UNAVAILABLE", "Selected slot is no longer available");
        }
        if (!slot.getStartAt().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "SLOT_UNAVAILABLE", "Cannot book a slot in the past");
        }

        List<Assignment> assignments = assignmentRepository.findByApplicationIdOrderByRoundNoAscCreatedAtAsc(app.id());
        Assignment matchingAssignment = assignments.stream()
                .filter(a -> a.getInterviewerId().equals(slot.getInterviewerId()))
                .filter(a -> !interviewRepository.existsByApplicationIdAndRoundNoAndStatus(
                        app.id(), a.getRoundNo(), InterviewStatus.SCHEDULED))
                .findFirst()
                .orElseThrow(() -> new ApiException(
                        HttpStatus.CONFLICT,
                        "POLICY_VIOLATION",
                        "Selected slot does not belong to an interviewer assigned to an open round for this application"));

        slot.setStatus(SlotStatus.BOOKED);
        slotRepository.save(slot);

        Interview saved = interviewRepository.saveAndFlush(
                new Interview(app.id(), slot.getId(), matchingAssignment.getRoundNo()));

        crossModuleGateway.transitionApplicationStatus(
                app.id(), app.status(), "INTERVIEW_SCHEDULED", candidate.id());

        return loadInterviewView(saved.getId());
    }

    @Transactional(readOnly = true)
    public PageResponse<InterviewResponse> list(
            CurrentUser caller, String status, Instant from, Instant to, int page, int size) {
        if (from != null && to != null && to.isBefore(from)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "'to' must not be before 'from'");
        }

        String normalizedStatus = null;
        if (status != null && !status.isBlank()) {
            try {
                normalizedStatus = InterviewStatus.valueOf(status.trim().toUpperCase()).name();
            } catch (IllegalArgumentException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid interview status");
            }
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.clamp(size, 1, 100);
        int offset = safePage * safeSize;

        UUID scopeCandidateUserId = caller.isCandidate() ? caller.id() : null;
        UUID scopeInterviewerProfileId = caller.isInterviewer()
                ? interviewerService.requireProfileIdForUser(caller.id())
                : null;

        Long total = jdbcClient.sql("""
                SELECT COUNT(*)
                FROM interviews i
                JOIN slots s ON s.id = i.slot_id
                JOIN applications a ON a.id = i.application_id
                JOIN candidate_profiles cp ON cp.id = a.candidate_id
                WHERE (CAST(:status AS text) IS NULL OR i.status = :status)
                  AND (CAST(:from AS timestamptz) IS NULL OR s.start_at >= :from)
                  AND (CAST(:to AS timestamptz) IS NULL OR s.start_at <= :to)
                  AND (CAST(:candidateUserId AS uuid) IS NULL OR cp.user_id = :candidateUserId)
                  AND (CAST(:interviewerProfileId AS uuid) IS NULL OR s.interviewer_id = :interviewerProfileId)
                """)
                .param("status", normalizedStatus)
                .param("from", toTimestamp(from))
                .param("to", toTimestamp(to))
                .param("candidateUserId", scopeCandidateUserId)
                .param("interviewerProfileId", scopeInterviewerProfileId)
                .query(Long.class)
                .single();

        List<InterviewResponse> items = jdbcClient.sql("""
                SELECT i.id,
                       i.application_id,
                       i.round_no,
                       i.status,
                       cp.user_id AS candidate_user_id,
                       cu.name AS candidate_name,
                       ip.id AS interviewer_profile_id,
                       iu.name AS interviewer_name,
                       j.title AS job_title,
                       s.start_at,
                       s.end_at,
                       i.meeting_link
                FROM interviews i
                JOIN slots s ON s.id = i.slot_id
                JOIN applications a ON a.id = i.application_id
                JOIN jobs j ON j.id = a.job_id
                JOIN candidate_profiles cp ON cp.id = a.candidate_id
                JOIN users cu ON cu.id = cp.user_id
                JOIN interviewer_profiles ip ON ip.id = s.interviewer_id
                JOIN users iu ON iu.id = ip.user_id
                WHERE (CAST(:status AS text) IS NULL OR i.status = :status)
                  AND (CAST(:from AS timestamptz) IS NULL OR s.start_at >= :from)
                  AND (CAST(:to AS timestamptz) IS NULL OR s.start_at <= :to)
                  AND (CAST(:candidateUserId AS uuid) IS NULL OR cp.user_id = :candidateUserId)
                  AND (CAST(:interviewerProfileId AS uuid) IS NULL OR s.interviewer_id = :interviewerProfileId)
                ORDER BY s.start_at DESC
                LIMIT :limit OFFSET :offset
                """)
                .param("status", normalizedStatus)
                .param("from", toTimestamp(from))
                .param("to", toTimestamp(to))
                .param("candidateUserId", scopeCandidateUserId)
                .param("interviewerProfileId", scopeInterviewerProfileId)
                .param("limit", safeSize)
                .param("offset", offset)
                .query(this::mapInterviewResponse)
                .list();

        return new PageResponse<>(items, safePage, safeSize, total == null ? 0L : total);
    }

    @Transactional(readOnly = true)
    public InterviewResponse getById(CurrentUser caller, UUID interviewId) {
        InterviewContext ctx = requireContext(interviewId);
        if (!canView(caller, ctx)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have access to this interview");
        }
        return loadInterviewView(interviewId);
    }

    @Transactional
    public InterviewResponse updateMeetingLink(CurrentUser caller, UUID interviewId, UpdateInterviewRequest request) {
        InterviewContext ctx = requireContext(interviewId);
        boolean allowed = caller.isAdmin() || (caller.isInterviewer() && ctx.interviewerUserId().equals(caller.id()));
        if (!allowed) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only HR or the assigned interviewer can update the meeting link");
        }

        String link = request.meetingLink() == null ? null : request.meetingLink().trim();
        if (link != null && !link.isEmpty()) {
            validateHttpUrl(link);
        } else {
            link = null;
        }

        ctx.interview().setMeetingLink(link);
        interviewRepository.save(ctx.interview());
        return loadInterviewView(interviewId);
    }

    @Transactional
    public InterviewResponse reschedule(CurrentUser caller, UUID interviewId, RescheduleInterviewRequest request) {
        InterviewContext ctx = requireContext(interviewId);
        boolean isOwner = caller.isCandidate() && ctx.candidateUserId().equals(caller.id());
        if (!caller.isAdmin() && !isOwner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only HR or the candidate owner can reschedule this interview");
        }

        Interview interview = ctx.interview();
        if (interview.getStatus() != InterviewStatus.SCHEDULED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_TRANSITION", "Only scheduled interviews can be rescheduled");
        }

        Slot oldSlot = slotRepository.findByIdForUpdate(interview.getSlotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Current slot not found"));

        if (isOwner) {
            if (Duration.between(Instant.now(), oldSlot.getStartAt()).compareTo(CANDIDATE_POLICY_CUTOFF) <= 0) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "POLICY_VIOLATION",
                        "Candidates cannot reschedule within 24 hours of the interview");
            }
            if (interview.getRescheduleCount() >= MAX_CANDIDATE_RESCHEDULES) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "POLICY_VIOLATION",
                        "Maximum reschedule limit (2) reached");
            }
        }

        if (request.slotId().equals(oldSlot.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "New slot must differ from current slot");
        }

        Slot newSlot = slotRepository.findByIdForUpdate(request.slotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Target slot not found"));

        if (newSlot.getStatus() != SlotStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "SLOT_UNAVAILABLE", "Target slot is not available");
        }
        if (!newSlot.getStartAt().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "SLOT_UNAVAILABLE", "Cannot reschedule to a slot in the past");
        }

        boolean assigned = assignmentRepository.existsByApplicationIdAndInterviewerIdAndRoundNo(
                interview.getApplicationId(), newSlot.getInterviewerId(), interview.getRoundNo());
        if (!assigned) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "POLICY_VIOLATION",
                    "Target slot interviewer is not assigned to this application round");
        }

        // Release old slot only after new slot validation succeeds (FR-20).
        oldSlot.setStatus(SlotStatus.OPEN);
        newSlot.setStatus(SlotStatus.BOOKED);
        slotRepository.save(oldSlot);
        slotRepository.save(newSlot);

        interview.setSlotId(newSlot.getId());
        interview.incrementRescheduleCount();
        interviewRepository.saveAndFlush(interview);

        return loadInterviewView(interviewId);
    }

    @Transactional
    public InterviewResponse cancel(CurrentUser caller, UUID interviewId, CancelInterviewRequest request) {
        InterviewContext ctx = requireContext(interviewId);
        boolean isOwner = caller.isCandidate() && ctx.candidateUserId().equals(caller.id());
        if (!caller.isAdmin() && !isOwner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only HR or the candidate owner can cancel this interview");
        }

        Interview interview = ctx.interview();
        if (interview.getStatus() != InterviewStatus.SCHEDULED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_TRANSITION", "Only scheduled interviews can be cancelled");
        }

        Slot slot = slotRepository.findByIdForUpdate(interview.getSlotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Slot not found"));

        if (isOwner && Duration.between(Instant.now(), slot.getStartAt()).compareTo(CANDIDATE_POLICY_CUTOFF) <= 0) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "POLICY_VIOLATION",
                    "Candidates cannot cancel within 24 hours of the interview");
        }

        slot.setStatus(SlotStatus.OPEN);
        slotRepository.save(slot);

        interview.setStatus(InterviewStatus.CANCELLED);
        interview.setCancelReason(request == null ? null : request.reason());
        interviewRepository.saveAndFlush(interview);

        boolean hasAnotherScheduled = interviewRepository.existsByApplicationIdAndStatus(
                interview.getApplicationId(), InterviewStatus.SCHEDULED);
        if (!hasAnotherScheduled && "INTERVIEW_SCHEDULED".equals(ctx.application().status())) {
            crossModuleGateway.transitionApplicationStatus(
                    interview.getApplicationId(), ctx.application().status(), "SHORTLISTED", caller.id());
        }

        return loadInterviewView(interviewId);
    }

    @Transactional
    public InterviewResponse complete(CurrentUser caller, UUID interviewId) {
        InterviewContext ctx = requireContext(interviewId);
        if (!caller.isInterviewer() || !ctx.interviewerUserId().equals(caller.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the assigned interviewer can complete this interview");
        }

        Interview interview = ctx.interview();
        if (interview.getStatus() != InterviewStatus.SCHEDULED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_TRANSITION", "Only scheduled interviews can be marked completed");
        }

        interview.setStatus(InterviewStatus.COMPLETED);
        interviewRepository.saveAndFlush(interview);

        crossModuleGateway.transitionApplicationStatus(
                interview.getApplicationId(), ctx.application().status(), "INTERVIEW_COMPLETED", caller.id());

        return loadInterviewView(interviewId);
    }

    @Transactional(readOnly = true)
    public InterviewContext requireContext(UUID interviewId) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Interview not found"));
        Slot slot = slotRepository.findById(interview.getSlotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Slot not found"));
        CrossModuleGateway.ApplicationSummary app = crossModuleGateway.findApplication(interview.getApplicationId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Application not found"));
        InterviewerService.InterviewerRecord interviewer = interviewerService.findRecordById(slot.getInterviewerId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Interviewer not found"));
        return new InterviewContext(interview, slot, app, interviewer.profileId(), interviewer.userId(), interviewer.name());
    }

    private boolean canView(CurrentUser caller, InterviewContext ctx) {
        return caller.isAdmin()
                || (caller.isCandidate() && ctx.candidateUserId().equals(caller.id()))
                || (caller.isInterviewer() && ctx.interviewerUserId().equals(caller.id()));
    }

    private InterviewResponse loadInterviewView(UUID interviewId) {
        return jdbcClient.sql("""
                SELECT i.id,
                       i.application_id,
                       i.round_no,
                       i.status,
                       cp.user_id AS candidate_user_id,
                       cu.name AS candidate_name,
                       ip.id AS interviewer_profile_id,
                       iu.name AS interviewer_name,
                       j.title AS job_title,
                       s.start_at,
                       s.end_at,
                       i.meeting_link
                FROM interviews i
                JOIN slots s ON s.id = i.slot_id
                JOIN applications a ON a.id = i.application_id
                JOIN jobs j ON j.id = a.job_id
                JOIN candidate_profiles cp ON cp.id = a.candidate_id
                JOIN users cu ON cu.id = cp.user_id
                JOIN interviewer_profiles ip ON ip.id = s.interviewer_id
                JOIN users iu ON iu.id = ip.user_id
                WHERE i.id = :id
                """)
                .param("id", interviewId)
                .query(this::mapInterviewResponse)
                .optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Interview not found"));
    }

    private InterviewResponse mapInterviewResponse(ResultSet rs, int rowNum) throws SQLException {
        Instant startAt = rs.getTimestamp("start_at").toInstant();
        Instant endAt = rs.getTimestamp("end_at").toInstant();
        long durationMinutes = Duration.between(startAt, endAt).toMinutes();

        return new InterviewResponse(
                rs.getObject("id", UUID.class),
                rs.getObject("application_id", UUID.class),
                rs.getInt("round_no"),
                rs.getString("status"),
                new InterviewResponse.PersonSummary(
                        rs.getObject("candidate_user_id", UUID.class),
                        rs.getString("candidate_name")),
                new InterviewResponse.PersonSummary(
                        rs.getObject("interviewer_profile_id", UUID.class),
                        rs.getString("interviewer_name")),
                rs.getString("job_title"),
                startAt,
                endAt,
                durationMinutes,
                rs.getString("meeting_link"));
    }

    private Timestamp toTimestamp(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    private void validateHttpUrl(String value) {
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme();
            if (scheme == null || (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme))) {
                throw new IllegalArgumentException("Unsupported scheme");
            }
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "meetingLink must be a valid http(s) URL");
        }
    }

    public record InterviewContext(
            Interview interview,
            Slot slot,
            CrossModuleGateway.ApplicationSummary application,
            UUID interviewerProfileId,
            UUID interviewerUserId,
            String interviewerName) {

        public UUID candidateUserId() {
            return application.candidateUserId();
        }
    }
}
