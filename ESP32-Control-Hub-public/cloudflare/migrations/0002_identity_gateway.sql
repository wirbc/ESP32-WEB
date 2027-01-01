ALTER TABLE users ADD COLUMN password_salt TEXT;
ALTER TABLE device_commands ADD COLUMN delivered_at TEXT;
ALTER TABLE device_commands ADD COLUMN completed_at TEXT;
ALTER TABLE device_commands ADD COLUMN result TEXT;
CREATE INDEX device_commands_pending ON device_commands(device_id,status,created_at);
CREATE TABLE auth_attempts(email TEXT NOT NULL, attempted_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP);
CREATE INDEX auth_attempts_email_time ON auth_attempts(email,attempted_at);
