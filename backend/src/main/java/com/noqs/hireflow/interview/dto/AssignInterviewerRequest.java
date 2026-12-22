package com.noqs.hireflow.interview.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssignInterviewerRequest(
        @NotNull UUID interviewerId,
        @Min(1) int roundNo) {
}
