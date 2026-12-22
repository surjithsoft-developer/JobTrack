
-- Users
CREATE INDEX idx_users_email
ON users(email);

-- Job applications
CREATE INDEX idx_applications_user_status
ON job_applications(user_id, status);

CREATE INDEX idx_applications_user_applied_at
ON job_applications(user_id, applied_at);

CREATE INDEX idx_applications_company
ON job_applications(company_id);

-- Interviews
CREATE INDEX idx_interviews_application_date
ON interviews(application_id, scheduled_at);

-- Documents
CREATE INDEX idx_documents_user_uploaded
ON documents(user_id, uploaded_at);

-- Application notes
CREATE INDEX idx_notes_application_created
ON application_notes(application_id, created_at);

-- Reminders
CREATE INDEX idx_reminders_date_completed
ON reminders(reminder_at, is_completed);

-- Status history
CREATE INDEX idx_status_history_application_date
ON application_status_history(application_id, changed_at);

-- Refresh tokens
CREATE INDEX idx_refresh_tokens_hash
ON refresh_tokens(token_hash);

-- Activity logs
CREATE INDEX idx_activity_logs_user_created
ON activity_logs(user_id, created_at);
