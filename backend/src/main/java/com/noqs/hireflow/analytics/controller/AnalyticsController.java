package com.noqs.hireflow.analytics.controller;

import com.noqs.hireflow.analytics.dto.AnalyticsBucket;
import com.noqs.hireflow.analytics.dto.InterviewAnalyticsResponse;
import com.noqs.hireflow.analytics.dto.OverviewResponse;
import com.noqs.hireflow.analytics.service.AnalyticsService;
import com.noqs.hireflow.common.security.CurrentUserResolver;
import com.noqs.hireflow.common.security.UserRole;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final CurrentUserResolver currentUserResolver;

    public AnalyticsController(AnalyticsService analyticsService, CurrentUserResolver currentUserResolver) {
        this.analyticsService = analyticsService;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping("/overview")
    public OverviewResponse overview(
            Authentication authentication,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) UUID jobId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status) {
        currentUserResolver.requireRole(authentication, UserRole.ADMIN);
        return analyticsService.overview(new AnalyticsService.AnalyticsFilter(from, to, jobId, type, status));
    }

    @GetMapping("/applications")
    public List<AnalyticsBucket> applications(
            Authentication authentication,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) UUID jobId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "status") String groupBy) {
        currentUserResolver.requireRole(authentication, UserRole.ADMIN);
        return analyticsService.applications(
                new AnalyticsService.AnalyticsFilter(from, to, jobId, type, status),
                groupBy);
    }

    @GetMapping("/interviews")
    public InterviewAnalyticsResponse interviews(
            Authentication authentication,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) UUID jobId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status) {
        currentUserResolver.requireRole(authentication, UserRole.ADMIN);
        return analyticsService.interviews(new AnalyticsService.AnalyticsFilter(from, to, jobId, type, status));
    }
}
