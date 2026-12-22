package com.noqs.hireflow.interview.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public record CreateSlotsRequest(
        @NotEmpty List<@Valid SlotWindow> windows,
        @NotNull Integer durationMinutes) {

    public record SlotWindow(
            @NotNull Instant startAt,
            @NotNull Instant endAt) {
    }
}
