-- V6: Create task_event_outbox table
CREATE TABLE task_event_outbox (
    id UUID PRIMARY KEY,
    event_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    task_id UUID NOT NULL,
    project_id UUID NOT NULL,
    project_owner_id UUID NOT NULL,
    assignee_id UUID,
    actor_id UUID NOT NULL,
    schema_version INTEGER NOT NULL DEFAULT 1,
    payload JSONB NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP WITH TIME ZONE,
    published_at TIMESTAMP WITH TIME ZONE,
    last_error_summary TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_outbox_event_id UNIQUE (event_id)
);

CREATE INDEX idx_outbox_unpublished ON task_event_outbox (next_attempt_at, occurred_at)
    WHERE published_at IS NULL;
CREATE INDEX idx_outbox_task ON task_event_outbox (task_id);
CREATE INDEX idx_outbox_project ON task_event_outbox (project_id);
