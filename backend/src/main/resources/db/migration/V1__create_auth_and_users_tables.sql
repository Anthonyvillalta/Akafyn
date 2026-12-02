-- ============================================================================
-- V1: Usuarios, Dispositivos, Refresh Tokens y Códigos de Recuperación
-- Motor: MySQL 8.0 (InnoDB, utf8mb4_unicode_ci, UTC)
-- ============================================================================

CREATE TABLE users (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    email                 VARCHAR(180) NOT NULL,
    password_hash         VARCHAR(120) NOT NULL,
    full_name             VARCHAR(120) NOT NULL,
    phone                 VARCHAR(30)  NULL,
    avatar_url            VARCHAR(500) NULL,
    default_currency      CHAR(3)      NOT NULL DEFAULT 'PEN',
    timezone              VARCHAR(60)  NOT NULL DEFAULT 'America/Lima',
    theme_preference      VARCHAR(10)  NOT NULL DEFAULT 'DARK',
    status                VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    failed_login_attempts INT          NOT NULL DEFAULT 0,
    locked_until          DATETIME(6)  NULL,
    last_login_at         DATETIME(6)  NULL,
    created_at            DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at            DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT chk_users_theme CHECK (theme_preference IN ('DARK', 'LIGHT')),
    CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'LOCKED', 'DISABLED')),
    CONSTRAINT chk_users_failed_attempts CHECK (failed_login_attempts >= 0),
    INDEX idx_users_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_devices (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    user_id           BIGINT       NOT NULL,
    device_identifier VARCHAR(128) NOT NULL,
    device_name       VARCHAR(120) NOT NULL,
    platform          VARCHAR(30)  NOT NULL DEFAULT 'ANDROID',
    app_version       VARCHAR(30)  NULL,
    last_ip_address   VARCHAR(45)  NULL,
    last_seen_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    trusted           TINYINT(1)   NOT NULL DEFAULT 1,
    revoked_at        DATETIME(6)  NULL,
    created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_user_devices PRIMARY KEY (id),
    CONSTRAINT fk_user_devices_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_user_devices_user_identifier UNIQUE (user_id, device_identifier),
    INDEX idx_user_devices_user_last_seen (user_id, last_seen_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE refresh_tokens (
    id                BIGINT      NOT NULL AUTO_INCREMENT,
    user_id           BIGINT      NOT NULL,
    device_id         BIGINT      NULL,
    token_hash        CHAR(64)    NOT NULL,
    family_id         CHAR(36)    NOT NULL,
    expires_at        DATETIME(6) NOT NULL,
    revoked_at        DATETIME(6) NULL,
    revocation_reason VARCHAR(80) NULL,
    replaced_by_hash  CHAR(64)    NULL,
    created_at        DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_refresh_tokens PRIMARY KEY (id),
    CONSTRAINT uk_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_refresh_tokens_device FOREIGN KEY (device_id) REFERENCES user_devices (id) ON DELETE SET NULL,
    INDEX idx_refresh_tokens_user_active (user_id, revoked_at, expires_at),
    INDEX idx_refresh_tokens_family (family_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE password_reset_codes (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    code_hash  CHAR(64)    NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    attempts   INT         NOT NULL DEFAULT 0,
    used_at    DATETIME(6) NULL,
    revoked_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_password_reset_codes PRIMARY KEY (id),
    CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_password_reset_attempts CHECK (attempts >= 0),
    INDEX idx_password_reset_user_expires (user_id, expires_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
