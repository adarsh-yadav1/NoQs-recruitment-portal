package com.noqs.hireflow.interview.entity;

import com.noqs.hireflow.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "assignments")
public class Assignment extends BaseEntity {

    @Column(name = "application_id", nullable = false)
    private UUID applicationId;

    @Column(name = "interviewer_id", nullable = false)
    private UUID interviewerId;

    @Column(name = "round_no", nullable = false)
    private int roundNo;

    @Column(name = "assigned_by", nullable = false)
    private UUID assignedBy;

    protected Assignment() {
    }

    public Assignment(UUID applicationId, UUID interviewerId, int roundNo, UUID assignedBy) {
        this.applicationId = applicationId;
        this.interviewerId = interviewerId;
        this.roundNo = roundNo;
        this.assignedBy = assignedBy;
    }

    public UUID getApplicationId() {
        return applicationId;
    }

    public UUID getInterviewerId() {
        return interviewerId;
    }

    public int getRoundNo() {
        return roundNo;
    }

    public UUID getAssignedBy() {
        return assignedBy;
    }
}
