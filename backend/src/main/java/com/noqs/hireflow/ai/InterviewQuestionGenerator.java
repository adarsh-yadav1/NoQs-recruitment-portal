package com.noqs.hireflow.ai;

import java.util.List;

/**
 * Generates role-specific interview questions from job requirements, resume content, and round number.
 */
public interface InterviewQuestionGenerator {

    List<GeneratedQuestion> generate(QuestionPromptContext context);

    record QuestionPromptContext(
            String jobTitle,
            String jobDescription,
            List<String> requiredSkills,
            String resumeText,
            int roundNo) {
    }
}
