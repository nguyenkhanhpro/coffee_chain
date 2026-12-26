package com.coffeechain.module.audit.repositories;

import com.coffeechain.models.dto.responses.audit.AuditLogResponse;
import com.coffeechain.models.enums.AuditAction;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
public class AuditLogRepository {

    private static final String INSERT_SQL = """
            INSERT INTO audit_logs (actor_id, entity_type, entity_id, action, old_value, new_value)
            VALUES (:a, :t, :i, :ac, :o, :n)""";

    private static final String WHERE = """
            WHERE (CAST(:type AS VARCHAR) IS NULL OR entity_type = :type)
              AND (CAST(:eid AS VARCHAR) IS NULL OR entity_id = :eid)
              AND (CAST(:actor AS BIGINT) IS NULL OR actor_id = :actor)
              AND (CAST(:act AS VARCHAR) IS NULL OR action = :act)
              AND (CAST(:f AS TIMESTAMPTZ) IS NULL OR created_at >= :f)
              AND (CAST(:t AS TIMESTAMPTZ) IS NULL OR created_at < :t)""";

    private static final String COUNT_SQL = "SELECT COUNT(*) FROM audit_logs " + WHERE;

    private static final String SELECT_SQL =
            "SELECT id, actor_id, entity_type, entity_id, action, old_value, new_value, created_at FROM audit_logs "
                    + WHERE + " ORDER BY created_at DESC, id DESC LIMIT :size OFFSET :off";

    private final JdbcClient jdbc;

    public void insert(Long actorId, String entityType, String entityId, AuditAction action,
                       String oldValue, String newValue) {
        jdbc.sql(INSERT_SQL)
                .param("a", actorId, Types.BIGINT)
                .param("t", entityType)
                .param("i", entityId)
                .param("ac", action.name())
                .param("o", oldValue, Types.VARCHAR)
                .param("n", newValue, Types.VARCHAR)
                .update();
    }

    public long count(AuditLogFilter filter) {
        return bind(jdbc.sql(COUNT_SQL), filter)
                .query(Long.class)
                .single();
    }

    public List<AuditLogResponse> findAll(AuditLogFilter filter, int limit, long offset) {
        return bind(jdbc.sql(SELECT_SQL), filter)
                .param("size", limit)
                .param("off", offset)
                .query(this::mapRow)
                .list();
    }

    private JdbcClient.StatementSpec bind(JdbcClient.StatementSpec spec, AuditLogFilter filter) {
        return spec.param("type", filter.entityType(), Types.VARCHAR)
                .param("eid", filter.entityId(), Types.VARCHAR)
                .param("actor", filter.actorId(), Types.BIGINT)
                .param("act", filter.action(), Types.VARCHAR)
                .param("f", filter.from(), Types.TIMESTAMP_WITH_TIMEZONE)
                .param("t", filter.toExclusive(), Types.TIMESTAMP_WITH_TIMEZONE);
    }

    private AuditLogResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        long actor = rs.getLong("actor_id");
        boolean actorNull = rs.wasNull();
        return new AuditLogResponse(rs.getLong("id"), actorNull ? null : actor, rs.getString("entity_type"),
                rs.getString("entity_id"), AuditAction.valueOf(rs.getString("action")),
                rs.getString("old_value"), rs.getString("new_value"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant());
    }
}