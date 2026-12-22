package com.noqs.hireflow.interview.service;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Lightweight JDBC boundary for reading/updating tables owned by other modules
 * ({@code applications}, {@code candidate_profiles}, {@code jobs}, {@code resumes},
 * {@code users}, {@code status_history}) without introducing conflicting JPA entities.
 */
@Component
public class CrossModuleGateway {

    private final JdbcClient jdbcClient;

    public CrossModuleGateway(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Optional<ApplicationSummary> findApplication(UUID applicationId) {
        return jdbcClient.sql("""
                SELECT a.id,
                       a.job_id,
                       j.title AS job_title,
                       j.description AS job_description,
                       j.required_skills,
                       a.candidate_id,
                       cp.user_id AS candidate_user_id,
                       u.name AS candidate_name,
                       a.status,
                       a.additional_info
                FROM applications a
                JOIN jobs j ON j.id = a.job_id
                JOIN candidate_profiles cp ON cp.id = a.candidate_id
                JOIN users u ON u.id = cp.user_id
                WHERE a.id = :applicationId
                """)
                .param("applicationId", applicationId)
                .query(this::mapApplication)
                .optional();
    }

    public Optional<String> findResumeExtractedText(UUID applicationId) {
        return jdbcClient.sql("SELECT extracted_text FROM resumes WHERE application_id = :applicationId")
                .param("applicationId", applicationId)
                .query(String.class)
                .optional();
    }

    public Optional<UUID> findCandidateProfileIdByUserId(UUID userId) {
        return jdbcClient.sql("SELECT id FROM candidate_profiles WHERE user_id = :userId")
                .param("userId", userId)
                .query(UUID.class)
                .optional();
    }

    /**
     * Updates {@code applications.status}, increments {@code version}, and appends
     * an audit entry to {@code status_history} (BR-07).
     */
    public void transitionApplicationStatus(UUID applicationId, String fromStatus, String toStatus, UUID changedBy) {
        if (toStatus == null || toStatus.equals(fromStatus)) {
            return;
        }
        jdbcClient.sql("""
                UPDATE applications
                SET status = :toStatus,
                    version = version + 1,
                    updated_at = now()
                WHERE id = :applicationId
                """)
                .param("toStatus", toStatus)
                .param("applicationId", applicationId)
                .update();

        jdbcClient.sql("""
                INSERT INTO status_history (application_id, from_status, to_status, changed_by)
                VALUES (:applicationId, :fromStatus, :toStatus, :changedBy)
                """)
                .param("applicationId", applicationId)
                .param("fromStatus", fromStatus)
                .param("toStatus", toStatus)
                .param("changedBy", changedBy)
                .update();
    }

    private ApplicationSummary mapApplication(ResultSet rs, int rowNum) throws SQLException {
        return new ApplicationSummary(
                rs.getObject("id", UUID.class),
                rs.getObject("job_id", UUID.class),
                rs.getString("job_title"),
                rs.getString("job_description"),
                extractTextArray(rs, "required_skills"),
                rs.getObject("candidate_id", UUID.class),
                rs.getObject("candidate_user_id", UUID.class),
                rs.getString("candidate_name"),
                rs.getString("status"),
                rs.getString("additional_info"));
    }

    private List<String> extractTextArray(ResultSet rs, String column) throws SQLException {
        Array sqlArray = rs.getArray(column);
        if (sqlArray == null) {
            return List.of();
        }
        Object raw = sqlArray.getArray();
        if (raw instanceof String[] strings) {
            return Arrays.asList(strings);
        }
        if (raw instanceof Object[] objects) {
            return Arrays.stream(objects).map(String::valueOf).toList();
        }
        return List.of();
    }

    public record ApplicationSummary(
            UUID id,
            UUID jobId,
            String jobTitle,
            String jobDescription,
            List<String> requiredSkills,
            UUID candidateProfileId,
            UUID candidateUserId,
            String candidateName,
            String status,
            String additionalInfo) {
    }
}
