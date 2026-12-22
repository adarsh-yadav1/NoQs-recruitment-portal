package com.noqs.hireflow.interview.controller;

import com.noqs.hireflow.common.security.CurrentUser;
import com.noqs.hireflow.common.security.CurrentUserResolver;
import com.noqs.hireflow.common.security.UserRole;
import com.noqs.hireflow.interview.dto.CreateQuestionRequest;
import com.noqs.hireflow.interview.dto.QuestionResponse;
import com.noqs.hireflow.interview.dto.UpdateQuestionRequest;
import com.noqs.hireflow.interview.service.QuestionService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class QuestionController {

    private final QuestionService questionService;
    private final CurrentUserResolver currentUserResolver;

    public QuestionController(QuestionService questionService, CurrentUserResolver currentUserResolver) {
        this.questionService = questionService;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping("/interviews/{id}/questions")
    public List<QuestionResponse> list(Authentication authentication, @PathVariable UUID id) {
        CurrentUser interviewer = currentUserResolver.requireRole(authentication, UserRole.INTERVIEWER);
        return questionService.listForInterview(interviewer, id);
    }

    @PostMapping("/interviews/{id}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionResponse addManual(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody CreateQuestionRequest request) {
        CurrentUser interviewer = currentUserResolver.requireRole(authentication, UserRole.INTERVIEWER);
        return questionService.addManual(interviewer, id, request);
    }

    @PostMapping("/interviews/{id}/questions/generate")
    public List<QuestionResponse> generate(Authentication authentication, @PathVariable UUID id) {
        CurrentUser interviewer = currentUserResolver.requireRole(authentication, UserRole.INTERVIEWER);
        return questionService.generateAiQuestions(interviewer, id);
    }

    @PatchMapping("/questions/{id}")
    public QuestionResponse updateCompleted(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateQuestionRequest request) {
        CurrentUser interviewer = currentUserResolver.requireRole(authentication, UserRole.INTERVIEWER);
        return questionService.updateCompleted(interviewer, id, request);
    }
}
