package com.noqs.hireflow.interview.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record BookInterviewRequest(
        @NotNull UUID applicationId,
        @NotNull UUID slotId) {
}
