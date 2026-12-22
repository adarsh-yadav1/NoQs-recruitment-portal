package com.noqs.hireflow.interview.dto;

import java.util.UUID;

public record AssignmentResponse(UUID id, UUID interviewerId, int roundNo) {
}
