package com.noqs.hireflow.interview.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record RescheduleInterviewRequest(@NotNull UUID slotId) {
}
