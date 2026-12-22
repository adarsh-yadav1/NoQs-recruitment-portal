package com.noqs.hireflow.feedback.controller;

import com.noqs.hireflow.common.security.CurrentUser;
import com.noqs.hireflow.common.security.CurrentUserResolver;
import com.noqs.hireflow.common.security.UserRole;
import com.noqs.hireflow.feedback.dto.FeedbackResponse;
import com.noqs.hireflow.feedback.dto.SubmitFeedbackRequest;
import com.noqs.hireflow.feedback.service.FeedbackService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interviews/{id}/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;
    private final CurrentUserResolver currentUserResolver;

    public FeedbackController(FeedbackService feedbackService, CurrentUserResolver currentUserResolver) {
        this.feedbackService = feedbackService;
        this.currentUserResolver = currentUserResolver;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeedbackResponse submit(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody SubmitFeedbackRequest request) {
        CurrentUser interviewer = currentUserResolver.requireRole(authentication, UserRole.INTERVIEWER);
        return feedbackService.submit(interviewer, id, request);
    }

    @GetMapping
    public FeedbackResponse get(Authentication authentication, @PathVariable UUID id) {
        CurrentUser caller = currentUserResolver.requireRole(authentication, UserRole.ADMIN, UserRole.INTERVIEWER);
        return feedbackService.getByInterviewId(caller, id);
    }
}
