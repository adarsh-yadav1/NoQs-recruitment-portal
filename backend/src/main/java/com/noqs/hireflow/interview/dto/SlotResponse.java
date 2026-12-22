package com.noqs.hireflow.interview.dto;

import com.noqs.hireflow.interview.entity.Slot;
import java.time.Instant;
import java.util.UUID;

public record SlotResponse(
        UUID id,
        UUID interviewerId,
        Instant startAt,
        Instant endAt,
        String status) {

    public static SlotResponse from(Slot slot) {
        return new SlotResponse(
                slot.getId(),
                slot.getInterviewerId(),
                slot.getStartAt(),
                slot.getEndAt(),
                slot.getStatus().name());
    }
}
