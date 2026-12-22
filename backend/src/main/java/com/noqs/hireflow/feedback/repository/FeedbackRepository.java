package com.noqs.hireflow.feedback.repository;

import com.noqs.hireflow.feedback.entity.Feedback;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedbackRepository extends JpaRepository<Feedback, UUID> {

    boolean existsByInterviewId(UUID interviewId);

    Optional<Feedback> findByInterviewId(UUID interviewId);
}
