-- Adds the profile details and preferences to the users table.
-- Existing users get the defaults, so nobody has to fill anything in.
-- DEFAULT comes before NOT NULL so the same file runs on PostgreSQL and on the H2 test database.

ALTER TABLE users ADD COLUMN IF NOT EXISTS phone           VARCHAR(20);
ALTER TABLE users ADD COLUMN IF NOT EXISTS country         VARCHAR(60);
ALTER TABLE users ADD COLUMN IF NOT EXISTS language        VARCHAR(5)  DEFAULT 'en'     NOT NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS week_start      VARCHAR(6)  DEFAULT 'MONDAY' NOT NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS compact_numbers BOOLEAN     DEFAULT FALSE    NOT NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS budget_alerts   BOOLEAN     DEFAULT TRUE     NOT NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS goal_reminders  BOOLEAN     DEFAULT TRUE     NOT NULL;
