
-- Add activity entity information
ALTER TABLE activity_logs
    ADD COLUMN entity_type VARCHAR(50) NULL,
    ADD COLUMN entity_id BIGINT NULL,
    ADD COLUMN application_id BIGINT NULL;

-- Indexes for efficient activity timeline queries
CREATE INDEX idx_activity_user_created
    ON activity_logs (user_id, created_at);

CREATE INDEX idx_activity_application_created
    ON activity_logs (application_id, created_at);

-- Link activity to its job application
ALTER TABLE activity_logs
    ADD CONSTRAINT fk_activity_log_application
    FOREIGN KEY (application_id)
    REFERENCES job_applications(id)
    ON DELETE SET NULL;
