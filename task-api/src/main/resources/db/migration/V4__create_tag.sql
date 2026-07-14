-- V4: Create tag table
CREATE TABLE tag (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    name VARCHAR(50) NOT NULL,
    normalized_name VARCHAR(50) NOT NULL,
    color VARCHAR(7),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_tag_project FOREIGN KEY (project_id) REFERENCES project(id) ON DELETE CASCADE,
    CONSTRAINT uq_tag_project_name UNIQUE (project_id, normalized_name)
);

CREATE INDEX idx_tag_project ON tag (project_id);
