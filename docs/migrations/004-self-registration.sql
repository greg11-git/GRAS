-- Run in the same TiDB database before deploying the self-registration backend.
CREATE TABLE IF NOT EXISTS pending_registrations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(150) NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    code_hash VARCHAR(100) NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    request_count INT NOT NULL DEFAULT 0,
    window_started_at DATETIME(6) NULL,
    expires_at DATETIME(6) NOT NULL,
    consumed_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_pending_registrations_email UNIQUE (email),
    CONSTRAINT uk_pending_registrations_token UNIQUE (token_hash)
);
