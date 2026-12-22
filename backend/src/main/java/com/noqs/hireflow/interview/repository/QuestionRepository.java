package com.noqs.hireflow.interview.repository;

import com.noqs.hireflow.interview.entity.Question;
import com.noqs.hireflow.interview.entity.QuestionSource;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, UUID> {

    List<Question> findByInterviewIdOrderByCreatedAtAsc(UUID interviewId);

    @Modifying
    @Query("DELETE FROM Question q WHERE q.interviewId = :interviewId AND q.source = :source AND q.completed = false")
    void deleteUnfinishedByInterviewIdAndSource(
            @Param("interviewId") UUID interviewId,
            @Param("source") QuestionSource source);
}
