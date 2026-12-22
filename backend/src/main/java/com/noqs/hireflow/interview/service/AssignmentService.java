package com.noqs.hireflow.interview.service;

import com.noqs.hireflow.common.exception.ApiException;
import com.noqs.hireflow.interview.dto.AssignInterviewerRequest;
import com.noqs.hireflow.interview.dto.AssignmentResponse;
import com.noqs.hireflow.interview.entity.Assignment;
import com.noqs.hireflow.interview.repository.AssignmentRepository;
import com.noqs.hireflow.interview.repository.InterviewRepository;
import com.noqs.hireflow.interviewer.service.InterviewerService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final InterviewRepository interviewRepository;
    private final CrossModuleGateway crossModuleGateway;
    private final InterviewerService interviewerService;

    public AssignmentService(
            AssignmentRepository assignmentRepository,
            InterviewRepository interviewRepository,
            CrossModuleGateway crossModuleGateway,
            InterviewerService interviewerService) {
        this.assignmentRepository = assignmentRepository;
        this.interviewRepository = interviewRepository;
        this.crossModuleGateway = crossModuleGateway;
        this.interviewerService = interviewerService;
    }

    @Transactional
    public AssignmentResponse assign(UUID applicationId, AssignInterviewerRequest request, UUID assignedByUserId) {
        CrossModuleGateway.ApplicationSummary application = crossModuleGateway.findApplication(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Application not found"));

        if ("WITHDRAWN".equals(application.status()) || "REJECTED".equals(application.status())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "INVALID_TRANSITION",
                    "Cannot assign interviewers to a withdrawn or rejected application");
        }

        InterviewerService.InterviewerRecord interviewer = interviewerService
                .findRecordById(request.interviewerId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Interviewer not found"));

        if (!"ACTIVE".equals(interviewer.status())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "POLICY_VIOLATION",
                    "Only active interviewers can be assigned");
        }

        if (assignmentRepository.existsByApplicationIdAndInterviewerIdAndRoundNo(
                applicationId, request.interviewerId(), request.roundNo())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "POLICY_VIOLATION",
                    "Interviewer is already assigned to this application round");
        }

        Assignment saved = assignmentRepository.save(
                new Assignment(applicationId, request.interviewerId(), request.roundNo(), assignedByUserId));
        return new AssignmentResponse(saved.getId(), saved.getInterviewerId(), saved.getRoundNo());
    }

    @Transactional
    public void remove(UUID assignmentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Assignment not found"));

        if (interviewRepository.existsScheduledForAssignment(
                assignment.getApplicationId(), assignment.getRoundNo(), assignment.getInterviewerId())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SLOT_BOOKED",
                    "Cannot remove assignment while an interview is scheduled; cancel or reschedule first");
        }

        assignmentRepository.delete(assignment);
    }
}
