package com.noqs.hireflow.feedback.entity;

import com.noqs.hireflow.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "feedback")
public class Feedback extends BaseEntity {

    @Column(name = "interview_id", nullable = false, unique = true)
    private UUID interviewId;

    @Column(name = "author_id", nullable = false)
    private UUID authorId;

    @Column(name = "technical", nullable = false)
    private int technical;

    @Column(name = "communication", nullable = false)
    private int communication;

    @Column(name = "problem_solving", nullable = false)
    private int problemSolving;

    @Column(name = "subject_knowledge", nullable = false)
    private int subjectKnowledge;

    @Column(name = "overall", nullable = false)
    private int overall;

    @Column(name = "strengths", nullable = false)
    private String strengths;

    @Column(name = "weaknesses", nullable = false)
    private String weaknesses;

    @Enumerated(EnumType.STRING)
    @Column(name = "recommendation", nullable = false)
    private Recommendation recommendation;

    @Column(name = "notes")
    private String notes;

    protected Feedback() {
    }

    public Feedback(
            UUID interviewId,
            UUID authorId,
            int technical,
            int communication,
            int problemSolving,
            int subjectKnowledge,
            int overall,
            String strengths,
            String weaknesses,
            Recommendation recommendation,
            String notes) {
        this.interviewId = interviewId;
        this.authorId = authorId;
        this.technical = technical;
        this.communication = communication;
        this.problemSolving = problemSolving;
        this.subjectKnowledge = subjectKnowledge;
        this.overall = overall;
        this.strengths = strengths;
        this.weaknesses = weaknesses;
        this.recommendation = recommendation;
        this.notes = notes;
    }

    public UUID getInterviewId() {
        return interviewId;
    }

    public UUID getAuthorId() {
        return authorId;
    }

    public int getTechnical() {
        return technical;
    }

    public int getCommunication() {
        return communication;
    }

    public int getProblemSolving() {
        return problemSolving;
    }

    public int getSubjectKnowledge() {
        return subjectKnowledge;
    }

    public int getOverall() {
        return overall;
    }

    public String getStrengths() {
        return strengths;
    }

    public String getWeaknesses() {
        return weaknesses;
    }

    public Recommendation getRecommendation() {
        return recommendation;
    }

    public String getNotes() {
        return notes;
    }
}
