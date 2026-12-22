package com.noqs.hireflow.interviewer.controller;

import com.noqs.hireflow.common.api.PageResponse;
import com.noqs.hireflow.common.security.CurrentUserResolver;
import com.noqs.hireflow.common.security.UserRole;
import com.noqs.hireflow.interviewer.dto.InterviewerResponse;
import com.noqs.hireflow.interviewer.dto.UpdateInterviewerRequest;
import com.noqs.hireflow.interviewer.service.InterviewerService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interviewers")
public class InterviewerController {

    private final InterviewerService interviewerService;
    private final CurrentUserResolver currentUserResolver;

    public InterviewerController(InterviewerService interviewerService, CurrentUserResolver currentUserResolver) {
        this.interviewerService = interviewerService;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping
    public PageResponse<InterviewerResponse> list(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        currentUserResolver.requireRole(authentication, UserRole.ADMIN);
        return interviewerService.list(page, size);
    }

    @PatchMapping("/{id}")
    public InterviewerResponse update(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateInterviewerRequest request) {
        currentUserResolver.requireRole(authentication, UserRole.ADMIN);
        return interviewerService.update(id, request);
    }
}
