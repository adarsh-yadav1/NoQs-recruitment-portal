package com.noqs.hireflow.interview.controller;

import com.noqs.hireflow.common.security.CurrentUser;
import com.noqs.hireflow.common.security.CurrentUserResolver;
import com.noqs.hireflow.common.security.UserRole;
import com.noqs.hireflow.interview.dto.AssignInterviewerRequest;
import com.noqs.hireflow.interview.dto.AssignmentResponse;
import com.noqs.hireflow.interview.service.AssignmentService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AssignmentController {

    private final AssignmentService assignmentService;
    private final CurrentUserResolver currentUserResolver;

    public AssignmentController(AssignmentService assignmentService, CurrentUserResolver currentUserResolver) {
        this.assignmentService = assignmentService;
        this.currentUserResolver = currentUserResolver;
    }

    @PostMapping("/applications/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentResponse assign(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody AssignInterviewerRequest request) {
        CurrentUser hr = currentUserResolver.requireRole(authentication, UserRole.ADMIN);
        return assignmentService.assign(id, request, hr.id());
    }

    @DeleteMapping("/assignments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(Authentication authentication, @PathVariable UUID id) {
        currentUserResolver.requireRole(authentication, UserRole.ADMIN);
        assignmentService.remove(id);
    }
}
