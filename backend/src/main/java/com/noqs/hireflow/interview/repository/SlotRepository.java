package com.noqs.hireflow.interview.repository;

import com.noqs.hireflow.interview.entity.Slot;
import com.noqs.hireflow.interview.entity.SlotStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SlotRepository extends JpaRepository<Slot, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Slot s WHERE s.id = :id")
    Optional<Slot> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT COUNT(s) > 0 FROM Slot s
            WHERE s.interviewerId = :interviewerId
              AND s.status <> com.noqs.hireflow.interview.entity.SlotStatus.REMOVED
              AND s.startAt < :endAt
              AND s.endAt > :startAt
            """)
    boolean existsOverlapping(
            @Param("interviewerId") UUID interviewerId,
            @Param("startAt") Instant startAt,
            @Param("endAt") Instant endAt);

    @Query("""
            SELECT s FROM Slot s
            WHERE s.status <> com.noqs.hireflow.interview.entity.SlotStatus.REMOVED
              AND (:interviewerId IS NULL OR s.interviewerId = :interviewerId)
              AND (CAST(:from AS timestamp) IS NULL OR s.startAt >= :from)
              AND (CAST(:to AS timestamp) IS NULL OR s.startAt <= :to)
            ORDER BY s.startAt ASC
            """)
    List<Slot> findVisibleSlots(
            @Param("interviewerId") UUID interviewerId,
            @Param("from") Instant from,
            @Param("to") Instant to);

    @Query("""
            SELECT s FROM Slot s
            WHERE s.interviewerId IN :interviewerIds
              AND s.status = :status
              AND s.startAt > :after
            ORDER BY s.startAt ASC
            """)
    List<Slot> findAvailableForInterviewers(
            @Param("interviewerIds") Collection<UUID> interviewerIds,
            @Param("status") SlotStatus status,
            @Param("after") Instant after);
}
