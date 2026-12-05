-- GRAS / TiDB Cloud MySQL-compatible / one-time schema expansion.
-- Run only after exporting and testing a backup of the `test` database.
-- Run the preflight in docs/migration-preflight.sql and verify that
-- rooms, room_memberships, platform_admins, audit_events,
-- room_invitations and subscription_payments do not already exist.
-- This script is intentionally not idempotent: a partial failure requires
-- inspection before any rerun. Do not enable Hibernate schema auto-update.

CREATE TABLE rooms (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  trial_ends_at DATETIME(6) NULL
);

CREATE TABLE platform_admins (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  UNIQUE KEY uk_platform_admin_user (user_id)
);

CREATE TABLE room_memberships (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  room_id BIGINT NOT NULL,
  role VARCHAR(20) NOT NULL,
  active BOOLEAN NOT NULL,
  UNIQUE KEY uk_room_membership_user_room (user_id, room_id),
  KEY idx_room_memberships_room (room_id)
);

CREATE TABLE room_membership_permissions (
  membership_id BIGINT NOT NULL,
  permission VARCHAR(40) NOT NULL,
  KEY idx_room_membership_permissions_member (membership_id)
);

CREATE TABLE audit_events (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  actor_email VARCHAR(150) NOT NULL,
  room_id BIGINT NULL,
  action VARCHAR(60) NOT NULL,
  target_type VARCHAR(60) NOT NULL,
  target_id BIGINT NOT NULL,
  before_value VARCHAR(500) NULL,
  after_value VARCHAR(500) NULL,
  occurred_at DATETIME(6) NOT NULL,
  KEY idx_audit_room_time (room_id, occurred_at)
);

CREATE TABLE room_invitations (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  room_id BIGINT NOT NULL,
  email VARCHAR(150) NOT NULL,
  role VARCHAR(20) NOT NULL,
  token_hash VARCHAR(64) NOT NULL,
  code_hash VARCHAR(100) NOT NULL,
  attempt_count INT NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  consumed_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  UNIQUE KEY uk_room_invitations_token (token_hash),
  KEY idx_room_invitations_room (room_id)
);

CREATE TABLE subscription_payments (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  room_id BIGINT NOT NULL,
  period_start DATE NOT NULL,
  period_end DATE NOT NULL,
  amount DECIMAL(12,0) NOT NULL,
  currency VARCHAR(3) NOT NULL,
  payment_method VARCHAR(30) NOT NULL,
  external_reference VARCHAR(100) NULL,
  recorded_by VARCHAR(150) NOT NULL,
  recorded_at DATETIME(6) NOT NULL,
  UNIQUE KEY uk_subscription_room_period (room_id, period_start)
);

ALTER TABLE postes ADD COLUMN room_id BIGINT NULL;
ALTER TABLE tarifs ADD COLUMN room_id BIGINT NULL;
ALTER TABLE sessions ADD COLUMN room_id BIGINT NULL;
ALTER TABLE sessions_events ADD COLUMN room_id BIGINT NULL;
ALTER TABLE devices ADD COLUMN room_id BIGINT NULL;
ALTER TABLE device_commands ADD COLUMN room_id BIGINT NULL;
ALTER TABLE transactions ADD COLUMN room_id BIGINT NULL;

-- The production inventory on 2026-12-05 found one legacy installation.
-- Existing rows are assigned to room 1. Verify this is still true before use.
INSERT INTO rooms (id, name, status, created_at)
VALUES (1, 'Salle historique', 'ACTIVE', CURRENT_TIMESTAMP(6));

UPDATE postes SET room_id = 1 WHERE room_id IS NULL;
UPDATE tarifs SET room_id = 1 WHERE room_id IS NULL;
UPDATE sessions SET room_id = 1 WHERE room_id IS NULL;
UPDATE sessions_events SET room_id = 1 WHERE room_id IS NULL;
UPDATE devices SET room_id = 1 WHERE room_id IS NULL;
UPDATE device_commands SET room_id = 1 WHERE room_id IS NULL;
UPDATE transactions SET room_id = 1 WHERE room_id IS NULL;

ALTER TABLE postes MODIFY COLUMN room_id BIGINT NOT NULL;
ALTER TABLE tarifs MODIFY COLUMN room_id BIGINT NOT NULL;
ALTER TABLE sessions MODIFY COLUMN room_id BIGINT NOT NULL;
ALTER TABLE sessions_events MODIFY COLUMN room_id BIGINT NOT NULL;
ALTER TABLE devices MODIFY COLUMN room_id BIGINT NOT NULL;
ALTER TABLE device_commands MODIFY COLUMN room_id BIGINT NOT NULL;
ALTER TABLE transactions MODIFY COLUMN room_id BIGINT NOT NULL;

CREATE INDEX idx_postes_room ON postes (room_id);
CREATE INDEX idx_tarifs_room ON tarifs (room_id);
CREATE INDEX idx_sessions_room ON sessions (room_id);
CREATE INDEX idx_session_events_room ON sessions_events (room_id);
CREATE INDEX idx_devices_room ON devices (room_id);
CREATE INDEX idx_device_commands_room ON device_commands (room_id);
CREATE INDEX idx_transactions_room ON transactions (room_id);

-- The verified owner/platform-admin account is bound in the next script.
