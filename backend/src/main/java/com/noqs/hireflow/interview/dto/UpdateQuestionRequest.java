package com.noqs.hireflow.interview.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateQuestionRequest(@NotNull Boolean completed) {
}
