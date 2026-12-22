
CREATE TABLE reminders (

    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    application_id BIGINT NOT NULL,

    message VARCHAR(500) NOT NULL,

    reminder_at TIMESTAMP NOT NULL,

    is_completed BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_reminders_application

        FOREIGN KEY (application_id)

        REFERENCES job_applications(id)

        ON DELETE RESTRICT

);
