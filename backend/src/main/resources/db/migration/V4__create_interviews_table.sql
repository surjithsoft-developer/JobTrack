CREATE TABLE interviews (

    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    application_id BIGINT NOT NULL,

    interview_type VARCHAR(50),

    interview_round VARCHAR(100),

    scheduled_at TIMESTAMP,

    duration_minutes INT,

    meeting_link VARCHAR(500),

    location VARCHAR(255),

    interviewer_name VARCHAR(150),

    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',

    notes TEXT,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_interview_application
        FOREIGN KEY (application_id)
        REFERENCES job_applications(id)

);