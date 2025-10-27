-- Create test tables
CREATE TABLE IF NOT EXISTS project_checkpoint (
    id SERIAL PRIMARY KEY,
    project_key VARCHAR(50) NOT NULL,
    last_updated TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_project_key UNIQUE (project_key)
);
