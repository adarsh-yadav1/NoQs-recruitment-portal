package com.noqs.hireflow.interview.controller;

import com.noqs.hireflow.common.security.CurrentUser;
import com.noqs.hireflow.common.security.CurrentUserResolver;
import com.noqs.hireflow.common.security.UserRole;
import com.noqs.hireflow.interview.dto.CreateSlotsRequest;
import com.noqs.hireflow.interview.dto.CreateSlotsResponse;
import com.noqs.hireflow.interview.dto.SlotResponse;
import com.noqs.hireflow.interview.service.SlotService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class SlotController {

    private final SlotService slotService;
    private final CurrentUserResolver currentUserResolver;

    public SlotController(SlotService slotService, CurrentUserResolver currentUserResolver) {
        this.slotService = slotService;
        this.currentUserResolver = currentUserResolver;
    }

    @PostMapping("/slots")
    @ResponseStatus(HttpStatus.CREATED)
    public CreateSlotsResponse create(
            Authentication authentication,
            @Valid @RequestBody CreateSlotsRequest request) {
        CurrentUser interviewer = currentUserResolver.requireRole(authentication, UserRole.INTERVIEWER);
        return slotService.createSlots(interviewer, request);
    }

    @GetMapping("/slots")
    public List<SlotResponse> list(
            Authentication authentication,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) UUID interviewerId) {
        CurrentUser caller = currentUserResolver.requireRole(authentication, UserRole.INTERVIEWER, UserRole.ADMIN);
        return slotService.listSlots(caller, from, to, interviewerId);
    }

    @DeleteMapping("/slots/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication authentication, @PathVariable UUID id) {
        CurrentUser interviewer = currentUserResolver.requireRole(authentication, UserRole.INTERVIEWER);
        slotService.deleteSlot(interviewer, id);
    }

    @GetMapping("/applications/{id}/slots")
    public List<SlotResponse> listForApplication(Authentication authentication, @PathVariable UUID id) {
        CurrentUser candidate = currentUserResolver.requireRole(authentication, UserRole.CANDIDATE);
        return slotService.listAvailableSlotsForApplication(candidate, id);
    }
}
