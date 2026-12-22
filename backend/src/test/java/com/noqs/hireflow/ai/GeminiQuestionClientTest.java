package com.noqs.hireflow.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.noqs.hireflow.interview.entity.QuestionCategory;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class GeminiQuestionClientTest {

        @Test
        void fallsBackToDeterministicRoleSpecificQuestionsWhenApiKeyMissing() {
                GeminiQuestionClient client = new GeminiQuestionClient(new ObjectMapper(), "", "gemini-3.5-flash-lite");

                List<GeneratedQuestion> questions = client
                                .generate(new InterviewQuestionGenerator.QuestionPromptContext(
                                                "Java Backend Intern",
                                                "Build Spring Boot REST APIs backed by PostgreSQL.",
                                                List.of("Java", "Spring Boot", "PostgreSQL"),
                                                "Built a task manager API in Java.",
                                                1));

                assertThat(questions).hasSizeGreaterThanOrEqualTo(5);
                Set<QuestionCategory> categories = questions.stream()
                                .map(GeneratedQuestion::category)
                                .collect(Collectors.toSet());
                assertThat(categories).containsExactlyInAnyOrder(
                                QuestionCategory.TECHNICAL,
                                QuestionCategory.PROJECT,
                                QuestionCategory.EXPERIENCE,
                                QuestionCategory.PROBLEM_SOLVING,
                                QuestionCategory.BEHAVIOURAL);
                assertThat(questions.get(0).text()).contains("Java");
        }
}

