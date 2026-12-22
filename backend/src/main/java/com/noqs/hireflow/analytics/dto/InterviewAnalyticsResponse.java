package com.noqs.hireflow.analytics.dto;

import java.util.List;
import java.util.UUID;

public record InterviewAnalyticsResponse(
        long completed,
        long pending,
        long cancelled,
        List<InterviewerWorkload> workload) {

    public record InterviewerWorkload(UUID interviewerId, String name, long count) {
    }
}
