package com.noqs.hireflow.interviewer.service;

import com.noqs.hireflow.common.api.PageResponse;
import com.noqs.hireflow.common.exception.ApiException;
import com.noqs.hireflow.interviewer.dto.InterviewerResponse;
import com.noqs.hireflow.interviewer.dto.UpdateInterviewerRequest;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages {@code interviewer_profiles} queries and HR updates without conflicting
 * with Adarsh's {@code user} / {@code auth} JPA entities.
 * <p>Note: {@code POST /api/interviewers} (account + invite token creation) stays
 * owned by Adarsh's auth/user module.
 */
@Service
public class InterviewerService {

    private final JdbcClient jdbcClient;

    public InterviewerService(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Transactional(readOnly = true)
    public PageResponse<InterviewerResponse> list(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.clamp(size, 1, 100);
        int offset = safePage * safeSize;

        Long total = jdbcClient.sql("""
                SELECT COUNT(*)
                FROM interviewer_profiles ip
                JOIN users u ON u.id = ip.user_id
                """)
                .query(Long.class)
                .single();

        List<InterviewerResponse> items = jdbcClient.sql("""
                SELECT ip.id, u.name, u.email, ip.designation, ip.expertise, u.status
                FROM interviewer_profiles ip
                JOIN users u ON u.id = ip.user_id
                ORDER BY ip.created_at DESC
                LIMIT :limit OFFSET :offset
                """)
                .param("limit", safeSize)
                .param("offset", offset)
                .query(this::mapRow)
                .list();

        return new PageResponse<>(items, safePage, safeSize, total == null ? 0L : total);
    }

    @Transactional
    public InterviewerResponse update(UUID interviewerProfileId, UpdateInterviewerRequest request) {
        InterviewerRecord existing = findRecordById(interviewerProfileId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Interviewer not found"));

        if (request.designation() != null || request.expertise() != null) {
            String[] expertiseArr = request.expertise() == null
                    ? null
                    : request.expertise().toArray(String[]::new);

            jdbcClient.sql("""
                    UPDATE interviewer_profiles
                    SET designation = COALESCE(:designation, designation),
                        expertise = COALESCE(CAST(:expertise AS text[]), expertise),
                        updated_at = now()
                    WHERE id = :id
                    """)
                    .param("designation", request.designation())
                    .param("expertise", expertiseArr)
                    .param("id", interviewerProfileId)
                    .update();
        }

        if (request.status() != null) {
            jdbcClient.sql("""
                    UPDATE users
                    SET status = :status,
                        updated_at = now()
                    WHERE id = :userId
                    """)
                    .param("status", request.status())
                    .param("userId", existing.userId())
                    .update();
        }

        return findById(interviewerProfileId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Interviewer not found"));
    }

    @Transactional(readOnly = true)
    public Optional<InterviewerResponse> findById(UUID interviewerProfileId) {
        return jdbcClient.sql("""
                SELECT ip.id, u.name, u.email, ip.designation, ip.expertise, u.status
                FROM interviewer_profiles ip
                JOIN users u ON u.id = ip.user_id
                WHERE ip.id = :id
                """)
                .param("id", interviewerProfileId)
                .query(this::mapRow)
                .optional();
    }

    @Transactional(readOnly = true)
    public UUID requireProfileIdForUser(UUID userId) {
        return jdbcClient.sql("SELECT id FROM interviewer_profiles WHERE user_id = :userId")
                .param("userId", userId)
                .query(UUID.class)
                .optional()
                .orElseThrow(() -> new ApiException(
                        HttpStatus.FORBIDDEN, "FORBIDDEN", "Interviewer profile not found for current user"));
    }

    @Transactional(readOnly = true)
    public Optional<InterviewerRecord> findRecordById(UUID interviewerProfileId) {
        return jdbcClient.sql("""
                SELECT ip.id, ip.user_id, u.name, u.email, u.status
                FROM interviewer_profiles ip
                JOIN users u ON u.id = ip.user_id
                WHERE ip.id = :id
                """)
                .param("id", interviewerProfileId)
                .query((rs, rowNum) -> new InterviewerRecord(
                        rs.getObject("id", UUID.class),
                        rs.getObject("user_id", UUID.class),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("status")))
                .optional();
    }

    private InterviewerResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        Array sqlArray = rs.getArray("expertise");
        List<String> expertise = List.of();
        if (sqlArray != null) {
            Object raw = sqlArray.getArray();
            if (raw instanceof String[] strings) {
                expertise = Arrays.asList(strings);
            } else if (raw instanceof Object[] objects) {
                expertise = Arrays.stream(objects).map(String::valueOf).toList();
            }
        }
        return new InterviewerResponse(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("designation"),
                expertise,
                rs.getString("status"));
    }

    public record InterviewerRecord(UUID profileId, UUID userId, String name, String email, String status) {
    }
}
