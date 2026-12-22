package com.noqs.hireflow.interview.repository;

import com.noqs.hireflow.interview.entity.Assignment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {

    boolean existsByApplicationIdAndInterviewerIdAndRoundNo(UUID applicationId, UUID interviewerId, int roundNo);

    Optional<Assignment> findByApplicationIdAndInterviewerIdAndRoundNo(UUID applicationId, UUID interviewerId, int roundNo);

    List<Assignment> findByApplicationIdOrderByRoundNoAscCreatedAtAsc(UUID applicationId);

    List<Assignment> findByApplicationIdAndRoundNo(UUID applicationId, int roundNo);
}
