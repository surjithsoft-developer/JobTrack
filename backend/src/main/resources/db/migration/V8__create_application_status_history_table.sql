
CREATE TABLE application_status_history (

    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    application_id BIGINT NOT NULL,

    old_status VARCHAR(30),

    new_status VARCHAR(30) NOT NULL,

    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    changed_by_user_id BIGINT NOT NULL,

    CONSTRAINT fk_status_history_application
        FOREIGN KEY (application_id)
        REFERENCES job_applications(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_status_history_user
        FOREIGN KEY (changed_by_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT

);
