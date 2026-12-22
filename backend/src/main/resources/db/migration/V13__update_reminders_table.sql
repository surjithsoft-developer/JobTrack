
-- Rename message to title.
-- Keep VARCHAR(500) to preserve existing reminder messages.
ALTER TABLE reminders
CHANGE COLUMN message title VARCHAR(500) NOT NULL;

-- Add description.
ALTER TABLE reminders
ADD COLUMN description TEXT NULL;

-- Add updated_at initially as nullable.
ALTER TABLE reminders
ADD COLUMN updated_at DATETIME(6) NULL;

-- Preserve existing records by using created_at.
UPDATE reminders
SET updated_at = created_at
WHERE updated_at IS NULL;

-- Make updated_at mandatory.
ALTER TABLE reminders
MODIFY COLUMN updated_at DATETIME(6) NOT NULL;
