package com.noqs.hireflow.interview.dto;

import java.util.List;

public record CreateSlotsResponse(int created, List<SlotResponse> slots) {
}
