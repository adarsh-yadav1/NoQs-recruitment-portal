package com.noqs.hireflow.interview.entity;

import com.noqs.hireflow.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "interviews")
public class Interview extends BaseEntity {

    @Column(name = "application_id", nullable = false)
    private UUID applicationId;

    @Column(name = "slot_id", nullable = false)
    private UUID slotId;

    @Column(name = "round_no", nullable = false)
    private int roundNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private InterviewStatus status;

    @Column(name = "meeting_link")
    private String meetingLink;

    @Column(name = "reschedule_count", nullable = false)
    private int rescheduleCount;

    @Column(name = "cancel_reason")
    private String cancelReason;

    protected Interview() {
    }

    public Interview(UUID applicationId, UUID slotId, int roundNo) {
        this.applicationId = applicationId;
        this.slotId = slotId;
        this.roundNo = roundNo;
        this.status = InterviewStatus.SCHEDULED;
        this.rescheduleCount = 0;
    }

    public UUID getApplicationId() {
        return applicationId;
    }

    public UUID getSlotId() {
        return slotId;
    }

    public void setSlotId(UUID slotId) {
        this.slotId = slotId;
    }

    public int getRoundNo() {
        return roundNo;
    }

    public InterviewStatus getStatus() {
        return status;
    }

    public void setStatus(InterviewStatus status) {
        this.status = status;
    }

    public String getMeetingLink() {
        return meetingLink;
    }

    public void setMeetingLink(String meetingLink) {
        this.meetingLink = meetingLink;
    }

    public int getRescheduleCount() {
        return rescheduleCount;
    }

    public void incrementRescheduleCount() {
        this.rescheduleCount++;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public void setCancelReason(String cancelReason) {
        this.cancelReason = cancelReason;
    }
}
