package com.noqs.hireflow.analytics.service;

import com.noqs.hireflow.analytics.dto.AnalyticsBucket;
import com.noqs.hireflow.analytics.dto.InterviewAnalyticsResponse;
import com.noqs.hireflow.analytics.dto.OverviewResponse;
import com.noqs.hireflow.common.exception.ApiException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    private static final Set<String> VALID_TYPES = Set.of("INTERNSHIP", "FULL_TIME");
    private static final Set<String> VALID_APP_STATUSES = Set.of(
            "APPLIED",
            "UNDER_REVIEW",
            "SHORTLISTED",
            "INTERVIEW_SCHEDULED",
            "INTERVIEW_COMPLETED",
            "SELECTED",
            "REJECTED",
            "WITHDRAWN");

    private final JdbcClient jdbcClient;

    public AnalyticsService(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Transactional(readOnly = true)
    public OverviewResponse overview(AnalyticsFilter filter) {
        validateFilter(filter);

        AppCounts appCounts = jdbcClient.sql("""
                SELECT COUNT(*) AS total,
                       COUNT(*) FILTER (WHERE a.status IN ('SHORTLISTED', 'INTERVIEW_SCHEDULED', 'INTERVIEW_COMPLETED', 'SELECTED')) AS shortlisted,
                       COUNT(*) FILTER (WHERE a.status = 'REJECTED') AS rejected,
                       COUNT(*) FILTER (WHERE a.status = 'SELECTED') AS selected
                FROM applications a
                JOIN jobs j ON j.id = a.job_id
                WHERE (CAST(:from AS timestamptz) IS NULL OR a.created_at >= :from)
                  AND (CAST(:to AS timestamptz) IS NULL OR a.created_at <= :to)
                  AND (CAST(:jobId AS uuid) IS NULL OR a.job_id = :jobId)
                  AND (CAST(:type AS text) IS NULL OR j.type = :type)
                  AND (CAST(:status AS text) IS NULL OR a.status = :status)
                """)
                .param("from", toTimestamp(filter.from()))
                .param("to", toTimestamp(filter.to()))
                .param("jobId", filter.jobId())
                .param("type", filter.normalizedType())
                .param("status", filter.normalizedStatus())
                .query((rs, rowNum) -> new AppCounts(
                        rs.getLong("total"),
                        rs.getLong("shortlisted"),
                        rs.getLong("rejected"),
                        rs.getLong("selected")))
                .single();

        Long activeJobs = jdbcClient.sql("""
                SELECT COUNT(*)
                FROM jobs j
                WHERE j.status = 'OPEN'
                  AND (CAST(:jobId AS uuid) IS NULL OR j.id = :jobId)
                  AND (CAST(:type AS text) IS NULL OR j.type = :type)
                """)
                .param("jobId", filter.jobId())
                .param("type", filter.normalizedType())
                .query(Long.class)
                .single();

        InterviewCounts interviewCounts = queryInterviewCounts(filter);

        double conversionRate = appCounts.total() == 0
                ? 0.0
                : Math.round(((double) appCounts.selected() / appCounts.total()) * 10000.0) / 100.0;

        return new OverviewResponse(
                appCounts.total(),
                activeJobs == null ? 0L : activeJobs,
                appCounts.shortlisted(),
                appCounts.rejected(),
                interviewCounts.pending(),
                interviewCounts.completed(),
                appCounts.selected(),
                conversionRate);
    }

    @Transactional(readOnly = true)
    public List<AnalyticsBucket> applications(AnalyticsFilter filter, String groupBy) {
        validateFilter(filter);
        String key = groupBy == null || groupBy.isBlank() ? "status" : groupBy.trim().toLowerCase();

        String selectExpr = switch (key) {
            case "day" -> "to_char(date_trunc('day', a.created_at AT TIME ZONE 'UTC'), 'YYYY-MM-DD')";
            case "job" -> "j.title";
            case "status" -> "a.status";
            default -> throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "groupBy must be one of: day, job, status");
        };

        String orderBy = "day".equals(key) ? "bucket_key ASC" : "cnt DESC, bucket_key ASC";

        String sql = """
                SELECT %s AS bucket_key, COUNT(*) AS cnt
                FROM applications a
                JOIN jobs j ON j.id = a.job_id
                WHERE (CAST(:from AS timestamptz) IS NULL OR a.created_at >= :from)
                  AND (CAST(:to AS timestamptz) IS NULL OR a.created_at <= :to)
                  AND (CAST(:jobId AS uuid) IS NULL OR a.job_id = :jobId)
                  AND (CAST(:type AS text) IS NULL OR j.type = :type)
                  AND (CAST(:status AS text) IS NULL OR a.status = :status)
                GROUP BY bucket_key
                ORDER BY %s
                """.formatted(selectExpr, orderBy);

        return jdbcClient.sql(sql)
                .param("from", toTimestamp(filter.from()))
                .param("to", toTimestamp(filter.to()))
                .param("jobId", filter.jobId())
                .param("type", filter.normalizedType())
                .param("status", filter.normalizedStatus())
                .query((rs, rowNum) -> new AnalyticsBucket(rs.getString("bucket_key"), rs.getLong("cnt")))
                .list();
    }

    @Transactional(readOnly = true)
    public InterviewAnalyticsResponse interviews(AnalyticsFilter filter) {
        validateFilter(filter);
        InterviewCounts counts = queryInterviewCounts(filter);

        List<InterviewAnalyticsResponse.InterviewerWorkload> workload = jdbcClient.sql("""
                SELECT ip.id AS interviewer_id,
                       u.name AS interviewer_name,
                       COUNT(i.id) AS interview_count
                FROM interviews i
                JOIN slots s ON s.id = i.slot_id
                JOIN interviewer_profiles ip ON ip.id = s.interviewer_id
                JOIN users u ON u.id = ip.user_id
                JOIN applications a ON a.id = i.application_id
                JOIN jobs j ON j.id = a.job_id
                WHERE (CAST(:from AS timestamptz) IS NULL OR s.start_at >= :from)
                  AND (CAST(:to AS timestamptz) IS NULL OR s.start_at <= :to)
                  AND (CAST(:jobId AS uuid) IS NULL OR a.job_id = :jobId)
                  AND (CAST(:type AS text) IS NULL OR j.type = :type)
                  AND (CAST(:status AS text) IS NULL OR a.status = :status)
                GROUP BY ip.id, u.name
                ORDER BY interview_count DESC, u.name ASC
                """)
                .param("from", toTimestamp(filter.from()))
                .param("to", toTimestamp(filter.to()))
                .param("jobId", filter.jobId())
                .param("type", filter.normalizedType())
                .param("status", filter.normalizedStatus())
                .query((rs, rowNum) -> new InterviewAnalyticsResponse.InterviewerWorkload(
                        rs.getObject("interviewer_id", UUID.class),
                        rs.getString("interviewer_name"),
                        rs.getLong("interview_count")))
                .list();

        return new InterviewAnalyticsResponse(counts.completed(), counts.pending(), counts.cancelled(), workload);
    }

    private InterviewCounts queryInterviewCounts(AnalyticsFilter filter) {
        return jdbcClient.sql("""
                SELECT COUNT(*) FILTER (WHERE i.status = 'COMPLETED') AS completed,
                       COUNT(*) FILTER (WHERE i.status = 'SCHEDULED') AS pending,
                       COUNT(*) FILTER (WHERE i.status = 'CANCELLED') AS cancelled
                FROM interviews i
                JOIN slots s ON s.id = i.slot_id
                JOIN applications a ON a.id = i.application_id
                JOIN jobs j ON j.id = a.job_id
                WHERE (CAST(:from AS timestamptz) IS NULL OR s.start_at >= :from)
                  AND (CAST(:to AS timestamptz) IS NULL OR s.start_at <= :to)
                  AND (CAST(:jobId AS uuid) IS NULL OR a.job_id = :jobId)
                  AND (CAST(:type AS text) IS NULL OR j.type = :type)
                  AND (CAST(:status AS text) IS NULL OR a.status = :status)
                """)
                .param("from", toTimestamp(filter.from()))
                .param("to", toTimestamp(filter.to()))
                .param("jobId", filter.jobId())
                .param("type", filter.normalizedType())
                .param("status", filter.normalizedStatus())
                .query((rs, rowNum) -> new InterviewCounts(
                        rs.getLong("completed"),
                        rs.getLong("pending"),
                        rs.getLong("cancelled")))
                .single();
    }

    private void validateFilter(AnalyticsFilter filter) {
        if (filter.from() != null && filter.to() != null && filter.to().isBefore(filter.from())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "'to' must not be before 'from'");
        }
        if (filter.normalizedType() != null && !VALID_TYPES.contains(filter.normalizedType())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "type must be INTERNSHIP or FULL_TIME");
        }
        if (filter.normalizedStatus() != null && !VALID_APP_STATUSES.contains(filter.normalizedStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid application status filter");
        }
    }

    private Timestamp toTimestamp(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    public record AnalyticsFilter(Instant from, Instant to, UUID jobId, String type, String status) {
        String normalizedType() {
            return type == null || type.isBlank() ? null : type.trim().toUpperCase();
        }

        String normalizedStatus() {
            return status == null || status.isBlank() ? null : status.trim().toUpperCase();
        }
    }

    private record AppCounts(long total, long shortlisted, long rejected, long selected) {
    }

    private record InterviewCounts(long completed, long pending, long cancelled) {
    }
}
