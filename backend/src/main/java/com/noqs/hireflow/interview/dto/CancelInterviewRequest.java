package com.noqs.hireflow.interview.dto;

import jakarta.validation.constraints.Size;

public record CancelInterviewRequest(@Size(max = 500) String reason) {
}
