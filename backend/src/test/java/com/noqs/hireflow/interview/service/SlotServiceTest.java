package com.noqs.hireflow.interview.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.noqs.hireflow.common.exception.ApiException;
import com.noqs.hireflow.common.security.CurrentUser;
import com.noqs.hireflow.common.security.UserRole;
import com.noqs.hireflow.interview.dto.CreateSlotsRequest;
import com.noqs.hireflow.interview.dto.CreateSlotsResponse;
import com.noqs.hireflow.interview.entity.Slot;
import com.noqs.hireflow.interview.entity.SlotStatus;
import com.noqs.hireflow.interview.repository.AssignmentRepository;
import com.noqs.hireflow.interview.repository.InterviewRepository;
import com.noqs.hireflow.interview.repository.SlotRepository;
import com.noqs.hireflow.interviewer.service.InterviewerService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class SlotServiceTest {

    private SlotRepository slotRepository;
    private InterviewerService interviewerService;
    private SlotService slotService;

    private final UUID userId = UUID.randomUUID();
    private final UUID profileId = UUID.randomUUID();
    private final CurrentUser interviewer = new CurrentUser(userId, UserRole.INTERVIEWER);

    @BeforeEach
    void setUp() {
        slotRepository = mock(SlotRepository.class);
        AssignmentRepository assignmentRepository = mock(AssignmentRepository.class);
        InterviewRepository interviewRepository = mock(InterviewRepository.class);
        interviewerService = mock(InterviewerService.class);
        CrossModuleGateway crossModuleGateway = mock(CrossModuleGateway.class);

        slotService = new SlotService(
                slotRepository, assignmentRepository, interviewRepository, interviewerService, crossModuleGateway);

        when(interviewerService.requireProfileIdForUser(userId)).thenReturn(profileId);
    }

    @Test
    void slicesWindowIntoRequestedDurationSlots() {
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
        Instant end = start.plus(90, ChronoUnit.MINUTES);
        when(slotRepository.existsOverlapping(any(), any(), any())).thenReturn(false);
        when(slotRepository.saveAllAndFlush(anyList())).thenAnswer(inv -> inv.getArgument(0));

        CreateSlotsResponse response = slotService.createSlots(
                interviewer,
                new CreateSlotsRequest(List.of(new CreateSlotsRequest.SlotWindow(start, end)), 30));

        assertThat(response.created()).isEqualTo(3);
        assertThat(response.slots()).hasSize(3);
        assertThat(response.slots().get(0).startAt()).isEqualTo(start);
        assertThat(response.slots().get(2).endAt()).isEqualTo(end);
    }

    @Test
    void rejectsUnsupportedDuration() {
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS);
        Instant end = start.plus(60, ChronoUnit.MINUTES);

        assertThatThrownBy(() -> slotService.createSlots(
                interviewer,
                new CreateSlotsRequest(List.of(new CreateSlotsRequest.SlotWindow(start, end)), 25)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).code()).isEqualTo("VALIDATION_FAILED"));
    }

    @Test
    void rejectsOverlappingWindowsInSameRequest() {
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS);
        CreateSlotsRequest req = new CreateSlotsRequest(
                List.of(
                        new CreateSlotsRequest.SlotWindow(start, start.plus(60, ChronoUnit.MINUTES)),
                        new CreateSlotsRequest.SlotWindow(
                                start.plus(30, ChronoUnit.MINUTES), start.plus(90, ChronoUnit.MINUTES))),
                30);

        assertThatThrownBy(() -> slotService.createSlots(interviewer, req))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).code()).isEqualTo("SLOT_OVERLAP"));
    }

    @Test
    void refusesDeletingBookedSlot() {
        UUID slotId = UUID.randomUUID();
        Slot booked = new Slot(
                profileId,
                Instant.now().plus(2, ChronoUnit.DAYS),
                Instant.now().plus(2, ChronoUnit.DAYS).plus(30, ChronoUnit.MINUTES),
                SlotStatus.BOOKED);
        when(slotRepository.findByIdForUpdate(slotId)).thenReturn(Optional.of(booked));

        assertThatThrownBy(() -> slotService.deleteSlot(interviewer, slotId))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException api = (ApiException) ex;
                    assertThat(api.status()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(api.code()).isEqualTo("SLOT_BOOKED");
                });
    }
}
