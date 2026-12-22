package com.noqs.hireflow.interview.service;

import com.noqs.hireflow.ai.GeneratedQuestion;
import com.noqs.hireflow.ai.InterviewQuestionGenerator;
import com.noqs.hireflow.common.exception.ApiException;
import com.noqs.hireflow.common.security.CurrentUser;
import com.noqs.hireflow.interview.dto.CreateQuestionRequest;
import com.noqs.hireflow.interview.dto.QuestionResponse;
import com.noqs.hireflow.interview.dto.UpdateQuestionRequest;
import com.noqs.hireflow.interview.entity.Question;
import com.noqs.hireflow.interview.entity.QuestionCategory;
import com.noqs.hireflow.interview.entity.QuestionSource;
import com.noqs.hireflow.interview.repository.QuestionRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final InterviewService interviewService;
    private final CrossModuleGateway crossModuleGateway;
    private final InterviewQuestionGenerator questionGenerator;

    public QuestionService(
            QuestionRepository questionRepository,
            InterviewService interviewService,
            CrossModuleGateway crossModuleGateway,
            InterviewQuestionGenerator questionGenerator) {
        this.questionRepository = questionRepository;
        this.interviewService = interviewService;
        this.crossModuleGateway = crossModuleGateway;
        this.questionGenerator = questionGenerator;
    }

    @Transactional(readOnly = true)
    public List<QuestionResponse> listForInterview(CurrentUser interviewer, UUID interviewId) {
        requireAssignedInterviewer(interviewer, interviewId);
        return questionRepository.findByInterviewIdOrderByCreatedAtAsc(interviewId).stream()
                .map(QuestionResponse::from)
                .toList();
    }

    @Transactional
    public QuestionResponse addManual(CurrentUser interviewer, UUID interviewId, CreateQuestionRequest request) {
        requireAssignedInterviewer(interviewer, interviewId);
        QuestionCategory category = parseCategory(request.category());
        Question saved = questionRepository.save(
                new Question(interviewId, category, request.text().trim(), QuestionSource.MANUAL));
        return QuestionResponse.from(saved);
    }

    @Transactional
    public List<QuestionResponse> generateAiQuestions(CurrentUser interviewer, UUID interviewId) {
        InterviewService.InterviewContext ctx = requireAssignedInterviewer(interviewer, interviewId);
        String resumeText = crossModuleGateway.findResumeExtractedText(ctx.application().id())
                .filter(text -> !text.isBlank())
                .orElse(ctx.application().additionalInfo());

        InterviewQuestionGenerator.QuestionPromptContext promptCtx =
                new InterviewQuestionGenerator.QuestionPromptContext(
                        ctx.application().jobTitle(),
                        ctx.application().jobDescription(),
                        ctx.application().requiredSkills(),
                        resumeText,
                        ctx.interview().getRoundNo());

        List<GeneratedQuestion> generated = questionGenerator.generate(promptCtx);

        // Replace only unfinished AI questions; keep completed AI and all MANUAL questions intact.
        questionRepository.deleteUnfinishedByInterviewIdAndSource(interviewId, QuestionSource.AI);
        questionRepository.flush();

        List<Question> toSave = generated.stream()
                .map(q -> new Question(interviewId, q.category(), q.text(), QuestionSource.AI))
                .toList();
        questionRepository.saveAll(toSave);

        return questionRepository.findByInterviewIdOrderByCreatedAtAsc(interviewId).stream()
                .map(QuestionResponse::from)
                .toList();
    }

    @Transactional
    public QuestionResponse updateCompleted(CurrentUser interviewer, UUID questionId, UpdateQuestionRequest request) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Question not found"));

        requireAssignedInterviewer(interviewer, question.getInterviewId());
        question.setCompleted(request.completed());
        Question saved = questionRepository.save(question);
        return QuestionResponse.from(saved);
    }

    private InterviewService.InterviewContext requireAssignedInterviewer(CurrentUser interviewer, UUID interviewId) {
        InterviewService.InterviewContext ctx = interviewService.requireContext(interviewId);
        if (!ctx.interviewerUserId().equals(interviewer.id())) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN",
                    "Only the assigned interviewer can access or manage interview questions");
        }
        return ctx;
    }

    private QuestionCategory parseCategory(String raw) {
        String normalized = raw == null ? "" : raw.trim().toUpperCase().replace(' ', '_').replace('-', '_');
        if ("BEHAVIORAL".equals(normalized)) {
            return QuestionCategory.BEHAVIOURAL;
        }
        try {
            return QuestionCategory.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "category must be TECHNICAL, PROJECT, EXPERIENCE, PROBLEM_SOLVING or BEHAVIOURAL");
        }
    }
}
