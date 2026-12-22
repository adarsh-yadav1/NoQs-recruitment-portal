package com.noqs.hireflow.interview.controller;

import com.noqs.hireflow.common.api.PageResponse;
import com.noqs.hireflow.common.security.CurrentUser;
import com.noqs.hireflow.common.security.CurrentUserResolver;
import com.noqs.hireflow.common.security.UserRole;
import com.noqs.hireflow.interview.dto.BookInterviewRequest;
import com.noqs.hireflow.interview.dto.CancelInterviewRequest;
import com.noqs.hireflow.interview.dto.InterviewResponse;
import com.noqs.hireflow.interview.dto.RescheduleInterviewRequest;
import com.noqs.hireflow.interview.dto.UpdateInterviewRequest;
import com.noqs.hireflow.interview.service.InterviewService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    private final InterviewService interviewService;
    private final CurrentUserResolver currentUserResolver;

    public InterviewController(InterviewService interviewService, CurrentUserResolver currentUserResolver) {
        this.interviewService = interviewService;
        this.currentUserResolver = currentUserResolver;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InterviewResponse book(
            Authentication authentication,
            @Valid @RequestBody BookInterviewRequest request) {
        CurrentUser candidate = currentUserResolver.requireRole(authentication, UserRole.CANDIDATE);
        return interviewService.book(candidate, request);
    }

    @GetMapping
    public PageResponse<InterviewResponse> list(
            Authentication authentication,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        CurrentUser caller = currentUserResolver.resolve(authentication);
        return interviewService.list(caller, status, from, to, page, size);
    }

    @GetMapping("/{id}")
    public InterviewResponse getById(Authentication authentication, @PathVariable UUID id) {
        CurrentUser caller = currentUserResolver.resolve(authentication);
        return interviewService.getById(caller, id);
    }

    @PatchMapping("/{id}")
    public InterviewResponse updateMeetingLink(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateInterviewRequest request) {
        CurrentUser caller = currentUserResolver.requireRole(authentication, UserRole.ADMIN, UserRole.INTERVIEWER);
        return interviewService.updateMeetingLink(caller, id, request);
    }

    @PostMapping("/{id}/reschedule")
    public InterviewResponse reschedule(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody RescheduleInterviewRequest request) {
        CurrentUser caller = currentUserResolver.requireRole(authentication, UserRole.CANDIDATE, UserRole.ADMIN);
        return interviewService.reschedule(caller, id, request);
    }

    @PostMapping("/{id}/cancel")
    public InterviewResponse cancel(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) CancelInterviewRequest request) {
        CurrentUser caller = currentUserResolver.requireRole(authentication, UserRole.CANDIDATE, UserRole.ADMIN);
        return interviewService.cancel(caller, id, request);
    }

    @PostMapping("/{id}/complete")
    public InterviewResponse complete(Authentication authentication, @PathVariable UUID id) {
        CurrentUser interviewer = currentUserResolver.requireRole(authentication, UserRole.INTERVIEWER);
        return interviewService.complete(interviewer, id);
    }
}
