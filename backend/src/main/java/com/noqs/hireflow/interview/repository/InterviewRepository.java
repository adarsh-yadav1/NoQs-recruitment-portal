package com.noqs.hireflow.interview.repository;

import com.noqs.hireflow.interview.entity.Interview;
import com.noqs.hireflow.interview.entity.InterviewStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InterviewRepository extends JpaRepository<Interview, UUID> {

    boolean existsByApplicationIdAndRoundNoAndStatus(UUID applicationId, int roundNo, InterviewStatus status);

    boolean existsBySlotIdAndStatus(UUID slotId, InterviewStatus status);

    boolean existsByApplicationIdAndStatus(UUID applicationId, InterviewStatus status);

    List<Interview> findByApplicationIdOrderByRoundNoAscCreatedAtAsc(UUID applicationId);

    @Query("""
            SELECT COUNT(i) > 0 FROM Interview i
            JOIN Slot s ON s.id = i.slotId
            WHERE i.applicationId = :applicationId
              AND i.roundNo = :roundNo
              AND i.status = com.noqs.hireflow.interview.entity.InterviewStatus.SCHEDULED
              AND s.interviewerId = :interviewerId
            """)
    boolean existsScheduledForAssignment(
            @Param("applicationId") UUID applicationId,
            @Param("roundNo") int roundNo,
            @Param("interviewerId") UUID interviewerId);
}
