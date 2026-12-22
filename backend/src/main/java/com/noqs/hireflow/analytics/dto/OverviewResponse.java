package com.noqs.hireflow.analytics.dto;

public record OverviewResponse(
        long totalApplications,
        long activeJobs,
        long shortlisted,
        long rejected,
        long pendingInterviews,
        long completedInterviews,
        long selected,
        double conversionRate) {
}
