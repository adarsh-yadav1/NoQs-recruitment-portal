package com.noqs.hireflow.feedback.service;

import com.noqs.hireflow.common.exception.ApiException;
import com.noqs.hireflow.common.security.CurrentUser;
import com.noqs.hireflow.feedback.dto.FeedbackResponse;
import com.noqs.hireflow.feedback.dto.SubmitFeedbackRequest;
import com.noqs.hireflow.feedback.entity.Feedback;
import com.noqs.hireflow.feedback.entity.Recommendation;
import com.noqs.hireflow.feedback.repository.FeedbackRepository;
import com.noqs.hireflow.interview.entity.InterviewStatus;
import com.noqs.hireflow.interview.service.InterviewService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final InterviewService interviewService;

    public FeedbackService(FeedbackRepository feedbackRepository, InterviewService interviewService) {
        this.feedbackRepository = feedbackRepository;
        this.interviewService = interviewService;
    }

    @Transactional
    public FeedbackResponse submit(CurrentUser interviewer, UUID interviewId, SubmitFeedbackRequest request) {
        InterviewService.InterviewContext ctx = interviewService.requireContext(interviewId);
        if (!ctx.interviewerUserId().equals(interviewer.id())) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN",
                    "Only the assigned interviewer can submit feedback for this interview");
        }
        if (ctx.interview().getStatus() != InterviewStatus.COMPLETED) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "INVALID_TRANSITION",
                    "Feedback can only be submitted after the interview is marked completed");
        }
        if (feedbackRepository.existsByInterviewId(interviewId)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "ALREADY_SUBMITTED",
                    "Feedback has already been submitted for this interview");
        }

        Feedback feedback = new Feedback(
                interviewId,
                interviewer.id(),
                request.technical(),
                request.communication(),
                request.problemSolving(),
                request.subjectKnowledge(),
                request.overall(),
                request.strengths().trim(),
                request.weaknesses().trim(),
                Recommendation.valueOf(request.recommendation().trim().toUpperCase()),
                request.notes() == null ? null : request.notes().trim());

        Feedback saved = feedbackRepository.saveAndFlush(feedback);
        return FeedbackResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public FeedbackResponse getByInterviewId(CurrentUser caller, UUID interviewId) {
        if (caller.isCandidate()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Candidates cannot access interview feedback");
        }

        // Verify interview exists first.
        interviewService.requireContext(interviewId);

        Feedback feedback = feedbackRepository.findByInterviewId(interviewId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Feedback not found"));

        if (!caller.isAdmin() && !feedback.getAuthorId().equals(caller.id())) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN",
                    "Only HR or the feedback author can view this feedback");
        }

        return FeedbackResponse.from(feedback);
    }
}
