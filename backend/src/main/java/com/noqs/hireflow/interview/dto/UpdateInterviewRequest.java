package com.noqs.hireflow.interview.dto;

import jakarta.validation.constraints.Size;

public record UpdateInterviewRequest(@Size(max = 500) String meetingLink) {
}
