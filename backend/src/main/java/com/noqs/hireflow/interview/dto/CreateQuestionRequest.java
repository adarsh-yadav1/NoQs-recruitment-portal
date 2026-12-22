package com.noqs.hireflow.interview.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateQuestionRequest(
        @NotBlank String category,
        @NotBlank @Size(max = 1000) String text) {
}
