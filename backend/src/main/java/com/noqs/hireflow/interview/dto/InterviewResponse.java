package com.noqs.hireflow.interview.dto;

import java.time.Instant;
import java.util.UUID;

public record InterviewResponse(
        UUID id,
        UUID applicationId,
        int roundNo,
        String status,
        PersonSummary candidate,
        PersonSummary interviewer,
        String jobTitle,
        Instant startAt,
        Instant endAt,
        long durationMinutes,
        String meetingLink) {

    public record PersonSummary(UUID id, String name) {
    }
}
