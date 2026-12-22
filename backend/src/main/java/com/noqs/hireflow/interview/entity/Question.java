package com.noqs.hireflow.interview.entity;

import com.noqs.hireflow.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "questions")
public class Question extends BaseEntity {

    @Column(name = "interview_id", nullable = false)
    private UUID interviewId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private QuestionCategory category;

    @Column(name = "text", nullable = false)
    private String text;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false)
    private QuestionSource source;

    @Column(name = "completed", nullable = false)
    private boolean completed;

    protected Question() {
    }

    public Question(UUID interviewId, QuestionCategory category, String text, QuestionSource source) {
        this.interviewId = interviewId;
        this.category = category;
        this.text = text;
        this.source = source;
        this.completed = false;
    }

    public UUID getInterviewId() {
        return interviewId;
    }

    public QuestionCategory getCategory() {
        return category;
    }

    public String getText() {
        return text;
    }

    public QuestionSource getSource() {
        return source;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}
