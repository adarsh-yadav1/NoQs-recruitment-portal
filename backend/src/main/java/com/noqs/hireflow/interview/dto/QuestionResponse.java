package com.noqs.hireflow.interview.dto;

import com.noqs.hireflow.interview.entity.Question;
import java.util.UUID;

public record QuestionResponse(
        UUID id,
        String category,
        String text,
        String source,
        boolean completed) {

    public static QuestionResponse from(Question question) {
        return new QuestionResponse(
                question.getId(),
                question.getCategory().name(),
                question.getText(),
                question.getSource().name(),
                question.isCompleted());
    }
}
