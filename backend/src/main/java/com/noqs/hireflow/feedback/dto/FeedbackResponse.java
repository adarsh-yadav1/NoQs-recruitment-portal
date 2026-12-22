package com.noqs.hireflow.feedback.dto;

import com.noqs.hireflow.feedback.entity.Feedback;

public record FeedbackResponse(
        int technical,
        int communication,
        int problemSolving,
        int subjectKnowledge,
        int overall,
        String strengths,
        String weaknesses,
        String recommendation,
        String notes) {

    public static FeedbackResponse from(Feedback feedback) {
        return new FeedbackResponse(
                feedback.getTechnical(),
                feedback.getCommunication(),
                feedback.getProblemSolving(),
                feedback.getSubjectKnowledge(),
                feedback.getOverall(),
                feedback.getStrengths(),
                feedback.getWeaknesses(),
                feedback.getRecommendation().name(),
                feedback.getNotes());
    }
}
