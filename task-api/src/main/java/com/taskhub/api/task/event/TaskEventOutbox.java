package com.taskhub.api.task.event;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "task_event_outbox")
public class TaskEventOutbox {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "event_id", nullable = false, unique = true, length = 36)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "task_id", nullable = false)
    private UUID taskId;

    @Column(name = "project_id", nullable = false)
    private UUID projectId;

    @Column(name = "project_owner_id", nullable = false)
    private UUID projectOwnerId;

    @Column(name = "assignee_id")
    private UUID assigneeId;

    @Column(name = "actor_id", nullable = false)
    private UUID actorId;

    @Column(name = "schema_version", nullable = false)
    private Integer schemaVersion = 1;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String payload;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "attempt_count", nullable = false)
    private Integer attemptCount = 0;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "last_error_summary")
    private String lastErrorSummary;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TaskEventOutbox() {}

    public TaskEventOutbox(String eventId, String eventType, UUID taskId, UUID projectId,
                           UUID projectOwnerId, UUID actorId, String payload, Instant occurredAt) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.taskId = taskId;
        this.projectId = projectId;
        this.projectOwnerId = projectOwnerId;
        this.actorId = actorId;
        this.payload = payload;
        this.occurredAt = occurredAt;
        this.nextAttemptAt = occurredAt;
    }

    public UUID getId() { return id; }
    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public UUID getTaskId() { return taskId; }
    public UUID getProjectId() { return projectId; }
    public UUID getProjectOwnerId() { return projectOwnerId; }
    public UUID getAssigneeId() { return assigneeId; }
    public UUID getActorId() { return actorId; }
    public Integer getSchemaVersion() { return schemaVersion; }
    public String getPayload() { return payload; }
    public Instant getOccurredAt() { return occurredAt; }
    public Integer getAttemptCount() { return attemptCount; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public String getLastErrorSummary() { return lastErrorSummary; }
    public Instant getCreatedAt() { return createdAt; }

    public void setAssigneeId(UUID assigneeId) { this.assigneeId = assigneeId; }
    public void setAttemptCount(Integer attemptCount) { this.attemptCount = attemptCount; }
    public void setNextAttemptAt(Instant nextAttemptAt) { this.nextAttemptAt = nextAttemptAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
    public void setLastErrorSummary(String lastErrorSummary) { this.lastErrorSummary = lastErrorSummary; }
}
