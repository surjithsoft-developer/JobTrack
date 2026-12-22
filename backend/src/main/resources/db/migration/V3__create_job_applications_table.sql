CREATE TABLE job_applications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    user_id BIGINT NOT NULL,
    company_id BIGINT,

    job_title VARCHAR(150) NOT NULL,
    job_type VARCHAR(50),
    location VARCHAR(150),

    job_url VARCHAR(500),
    salary_min DECIMAL(12,2),
    salary_max DECIMAL(12,2),

    status VARCHAR(30) NOT NULL DEFAULT 'APPLIED',
    applied_at DATE,
    description TEXT,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP NULL,

    CONSTRAINT fk_application_user
        FOREIGN KEY (user_id) REFERENCES users(id),

    CONSTRAINT fk_application_company
        FOREIGN KEY (company_id) REFERENCES companies(id),

    CONSTRAINT chk_salary_range
        CHECK (salary_min IS NULL OR salary_max IS NULL
               OR salary_min <= salary_max)
);