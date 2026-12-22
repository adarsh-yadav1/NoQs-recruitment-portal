package com.noqs.hireflow.interview.entity;

import com.noqs.hireflow.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "slots")
public class Slot extends BaseEntity {

    @Column(name = "interviewer_id", nullable = false)
    private UUID interviewerId;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SlotStatus status;

    protected Slot() {
    }

    public Slot(UUID interviewerId, Instant startAt, Instant endAt, SlotStatus status) {
        this.interviewerId = interviewerId;
        this.startAt = startAt;
        this.endAt = endAt;
        this.status = status;
    }

    public UUID getInterviewerId() {
        return interviewerId;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public SlotStatus getStatus() {
        return status;
    }

    public void setStatus(SlotStatus status) {
        this.status = status;
    }
}
