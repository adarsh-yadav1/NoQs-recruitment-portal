package com.noqs.hireflow.feedback.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SubmitFeedbackRequest(
        @Min(1) @Max(5) int technical,
        @Min(1) @Max(5) int communication,
        @Min(1) @Max(5) int problemSolving,
        @Min(1) @Max(5) int subjectKnowledge,
        @Min(1) @Max(5) int overall,
        @NotBlank @Size(max = 2000) String strengths,
        @NotBlank @Size(max = 2000) String weaknesses,
        @NotBlank @Pattern(regexp = "SELECT|HOLD|REJECT", message = "recommendation must be SELECT, HOLD or REJECT")
        String recommendation,
        @Size(max = 2000) String notes) {
}
