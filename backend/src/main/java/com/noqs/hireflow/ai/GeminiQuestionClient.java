package com.noqs.hireflow.ai;

import com.noqs.hireflow.interview.entity.QuestionCategory;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Gemini-backed {@link InterviewQuestionGenerator} using Spring's {@link RestClient}.
 * Gracefully falls back to deterministic, role-tailored questions when {@code GEMINI_API_KEY}
 * is absent or when Gemini is unavailable / returns malformed output.
 */
@Service
public class GeminiQuestionClient implements InterviewQuestionGenerator {

    private static final Logger log = LoggerFactory.getLogger(GeminiQuestionClient.class);
    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final int MAX_RESUME_CHARS = 4000;
    private static final int MAX_DESCRIPTION_CHARS = 2000;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String questionModel;

    public GeminiQuestionClient(
            ObjectMapper objectMapper,
            @Value("${app.gemini.api-key:}") String apiKey,
            @Value("${app.gemini.question-model:gemini-3.5-flash-lite}") String questionModel) {
        this.restClient = RestClient.builder().build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.questionModel = questionModel == null || questionModel.isBlank()
                ? "gemini-3.5-flash-lite"
                : questionModel.trim();
    }

    @Override
    public List<GeneratedQuestion> generate(QuestionPromptContext context) {
        if (apiKey.isEmpty()) {
            log.info("GEMINI_API_KEY is not configured; using deterministic fallback interview questions");
            return buildFallbackQuestions(context);
        }

        try {
            String prompt = buildPrompt(context);
            Map<String, Object> body = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                    "generationConfig", Map.of(
                            "responseMimeType", "application/json",
                            "temperature", 0.4));

            String url = GEMINI_BASE_URL + questionModel + ":generateContent";
            String rawResponse = restClient.post()
                    .uri(url)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            List<GeneratedQuestion> parsed = parseGeminiResponse(rawResponse);
            if (!parsed.isEmpty()) {
                return parsed;
            }
            log.warn("Gemini returned no valid interview questions; using deterministic fallback");
        } catch (Exception ex) {
            log.warn("Gemini interview question generation failed ({}); using deterministic fallback", ex.getMessage());
        }

        return buildFallbackQuestions(context);
    }

    private String buildPrompt(QuestionPromptContext ctx) {
        String skills = ctx.requiredSkills() == null || ctx.requiredSkills().isEmpty()
                ? "General software engineering"
                : String.join(", ", ctx.requiredSkills());
        String description = truncate(ctx.jobDescription(), MAX_DESCRIPTION_CHARS);
        String resume = truncate(ctx.resumeText(), MAX_RESUME_CHARS);

        return """
                Generate exactly 8 concise, role-specific interview questions for Round %d of hiring for "%s".
                Return strictly a JSON array where each element has:
                - "category": one of TECHNICAL, PROJECT, EXPERIENCE, PROBLEM_SOLVING, BEHAVIOURAL
                - "text": the interview question string (no numbering, no markdown).

                Cover all 5 categories at least once.

                Required skills: %s
                Job description:
                %s

                Candidate resume excerpt (use only for tailored technical/project questions; do not include personal identifiers):
                %s
                """.formatted(ctx.roundNo(), ctx.jobTitle(), skills, description, resume);
    }

    private List<GeneratedQuestion> parseGeminiResponse(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            return List.of();
        }
        JsonNode root = objectMapper.readTree(rawResponse);
        JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
        if (textNode.isMissingNode() || textNode.isNull()) {
            return List.of();
        }
        String rawText = textNode.asString("");
        if (rawText.isBlank()) {
            return List.of();
        }

        String jsonText = stripCodeFences(rawText.trim());
        JsonNode parsedNode = objectMapper.readTree(jsonText);
        JsonNode arrayNode = parsedNode.isArray() ? parsedNode : parsedNode.path("questions");
        if (!arrayNode.isArray()) {
            return List.of();
        }

        List<GeneratedQuestion> results = new ArrayList<>();
        for (JsonNode item : arrayNode) {
            String rawCategory = item.path("category").asString("");
            String text = item.path("text").asString("").trim();
            if (text.isEmpty()) {
                continue;
            }
            QuestionCategory category = parseCategory(rawCategory);
            results.add(new GeneratedQuestion(category, text));
        }
        return results;
    }

    private QuestionCategory parseCategory(String raw) {
        String normalized = raw == null ? "" : raw.trim().toUpperCase().replace(' ', '_').replace('-', '_');
        if ("BEHAVIORAL".equals(normalized)) {
            return QuestionCategory.BEHAVIOURAL;
        }
        try {
            return QuestionCategory.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return QuestionCategory.TECHNICAL;
        }
    }

    private String stripCodeFences(String text) {
        if (text.startsWith("```")) {
            int firstNewline = text.indexOf('\n');
            int lastFence = text.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                return text.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return text;
    }

    private String truncate(String value, int maxChars) {
        if (value == null || value.isBlank()) {
            return "Not provided";
        }
        String trimmed = value.trim();
        return trimmed.length() <= maxChars ? trimmed : trimmed.substring(0, maxChars);
    }

    List<GeneratedQuestion> buildFallbackQuestions(QuestionPromptContext ctx) {
        String role = ctx.jobTitle() == null || ctx.jobTitle().isBlank() ? "this role" : ctx.jobTitle();
        List<String> skills = ctx.requiredSkills() == null ? List.of() : ctx.requiredSkills();
        String primarySkill = skills.isEmpty() ? "your primary programming language" : skills.get(0);
        String secondarySkill = skills.size() > 1 ? skills.get(1) : "databases and REST APIs";

        return List.of(
                new GeneratedQuestion(
                        QuestionCategory.TECHNICAL,
                        "Explain the core concepts and common pitfalls you have encountered while working with "
                                + primarySkill + "."),
                new GeneratedQuestion(
                        QuestionCategory.TECHNICAL,
                        "How would you apply " + secondarySkill + " to build a reliable feature for the "
                                + role + " position?"),
                new GeneratedQuestion(
                        QuestionCategory.PROJECT,
                        "Walk through the most challenging project on your resume. What architectural trade-offs did you make?"),
                new GeneratedQuestion(
                        QuestionCategory.EXPERIENCE,
                        "Describe a bug or production issue you diagnosed end-to-end and how you prevented it from recurring."),
                new GeneratedQuestion(
                        QuestionCategory.PROBLEM_SOLVING,
                        "For Round " + ctx.roundNo() + ": how would you break down an ambiguous requirement for "
                                + role + " into testable tasks and handle edge cases?"),
                new GeneratedQuestion(
                        QuestionCategory.BEHAVIOURAL,
                        "Tell me about a time you disagreed with a technical decision on a team and how you resolved it."));
    }
}
