-- V2: Create project table
CREATE TABLE project (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(2000),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_project_owner FOREIGN KEY (owner_id) REFERENCES app_user(id),
    CONSTRAINT chk_project_status CHECK (status IN ('ACTIVE', 'ARCHIVED'))
);

CREATE UNIQUE INDEX uq_project_owner_name ON project (owner_id, LOWER(name));
CREATE INDEX idx_project_owner ON project (owner_id);
CREATE INDEX idx_project_owner_status ON project (owner_id, status);
CREATE INDEX idx_project_updated_at ON project (updated_at);
