package com.noqs.hireflow.feedback.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.noqs.hireflow.common.exception.ApiException;
import com.noqs.hireflow.common.security.CurrentUser;
import com.noqs.hireflow.common.security.UserRole;
import com.noqs.hireflow.feedback.dto.FeedbackResponse;
import com.noqs.hireflow.feedback.dto.SubmitFeedbackRequest;
import com.noqs.hireflow.feedback.repository.FeedbackRepository;
import com.noqs.hireflow.interview.entity.Interview;
import com.noqs.hireflow.interview.entity.InterviewStatus;
import com.noqs.hireflow.interview.entity.Slot;
import com.noqs.hireflow.interview.entity.SlotStatus;
import com.noqs.hireflow.interview.service.CrossModuleGateway;
import com.noqs.hireflow.interview.service.InterviewService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class FeedbackServiceTest {

    private FeedbackRepository feedbackRepository;
    private InterviewService interviewService;
    private FeedbackService feedbackService;

    private final UUID interviewId = UUID.randomUUID();
    private final UUID interviewerUserId = UUID.randomUUID();
    private final CurrentUser interviewer = new CurrentUser(interviewerUserId, UserRole.INTERVIEWER);

    @BeforeEach
    void setUp() {
        feedbackRepository = mock(FeedbackRepository.class);
        interviewService = mock(InterviewService.class);
        feedbackService = new FeedbackService(feedbackRepository, interviewService);
    }

    @Test
    void rejectsFeedbackBeforeInterviewCompleted() {
        Interview scheduled = new Interview(UUID.randomUUID(), UUID.randomUUID(), 1);
        mockContext(scheduled);

        assertThatThrownBy(() -> feedbackService.submit(interviewer, interviewId, sampleRequest()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).code()).isEqualTo("INVALID_TRANSITION"));
    }

    @Test
    void rejectsDuplicateFeedback() {
        Interview completed = new Interview(UUID.randomUUID(), UUID.randomUUID(), 1);
        completed.setStatus(InterviewStatus.COMPLETED);
        mockContext(completed);
        when(feedbackRepository.existsByInterviewId(interviewId)).thenReturn(true);

        assertThatThrownBy(() -> feedbackService.submit(interviewer, interviewId, sampleRequest()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).code()).isEqualTo("ALREADY_SUBMITTED"));
    }

    @Test
    void submitsFeedbackSuccessfullyAfterCompletion() {
        Interview completed = new Interview(UUID.randomUUID(), UUID.randomUUID(), 1);
        completed.setStatus(InterviewStatus.COMPLETED);
        mockContext(completed);
        when(feedbackRepository.existsByInterviewId(interviewId)).thenReturn(false);
        when(feedbackRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        FeedbackResponse response = feedbackService.submit(interviewer, interviewId, sampleRequest());

        assertThat(response.overall()).isEqualTo(4);
        assertThat(response.recommendation()).isEqualTo("SELECT");
    }

    @Test
    void deniesCandidateAccessToFeedback() {
        CurrentUser candidate = new CurrentUser(UUID.randomUUID(), UserRole.CANDIDATE);

        assertThatThrownBy(() -> feedbackService.getByInterviewId(candidate, interviewId))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    private void mockContext(Interview interview) {
        Slot slot = new Slot(
                UUID.randomUUID(),
                Instant.now().plus(1, ChronoUnit.DAYS),
                Instant.now().plus(1, ChronoUnit.DAYS).plus(30, ChronoUnit.MINUTES),
                SlotStatus.BOOKED);
        CrossModuleGateway.ApplicationSummary app = new CrossModuleGateway.ApplicationSummary(
                interview.getApplicationId(),
                UUID.randomUUID(),
                "Java Intern",
                "Backend internship",
                List.of("Java", "Spring Boot"),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Asha",
                "INTERVIEW_COMPLETED",
                null);
        when(interviewService.requireContext(interviewId)).thenReturn(
                new InterviewService.InterviewContext(
                        interview, slot, app, slot.getInterviewerId(), interviewerUserId, "Ravi"));
    }

    private SubmitFeedbackRequest sampleRequest() {
        return new SubmitFeedbackRequest(
                4, 4, 4, 4, 4, "Strong Java basics", "Needs deeper SQL tuning", "SELECT", "Recommended for hire");
    }
}
