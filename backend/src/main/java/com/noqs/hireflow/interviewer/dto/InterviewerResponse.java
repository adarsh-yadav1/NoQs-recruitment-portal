package com.noqs.hireflow.interviewer.dto;

import java.util.List;
import java.util.UUID;

public record InterviewerResponse(
        UUID id,
        String name,
        String email,
        String designation,
        List<String> expertise,
        String status) {
}
