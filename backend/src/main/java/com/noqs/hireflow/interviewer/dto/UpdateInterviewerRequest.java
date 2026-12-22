package com.noqs.hireflow.interviewer.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateInterviewerRequest(
        @Size(max = 120) String designation,
        @Size(max = 30) List<@Size(min = 1, max = 60) String> expertise,
        @Pattern(regexp = "PENDING|ACTIVE|DISABLED", message = "status must be PENDING, ACTIVE or DISABLED")
        String status) {
}
