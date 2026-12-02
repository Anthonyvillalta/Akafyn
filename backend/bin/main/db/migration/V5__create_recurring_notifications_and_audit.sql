-- ============================================================================
-- V5: Recurrencias, Notificaciones, Auditoría e Idempotencia
-- ============================================================================

CREATE TABLE recurring_transactions (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    user_id             BIGINT         NOT NULL,
    account_id          BIGINT         NOT NULL,
    category_id         BIGINT         NOT NULL,
    transaction_type_id SMALLINT       NOT NULL,
    payment_method_id   SMALLINT       NULL,
    title               VARCHAR(120)   NOT NULL,
    description         VARCHAR(200)   NULL,
    amount              DECIMAL(19, 4) NOT NULL,
    currency            CHAR(3)        NOT NULL DEFAULT 'PEN',
    frequency           VARCHAR(20)    NOT NULL,
    interval_value      INT            NOT NULL DEFAULT 1,
    start_date          DATE           NOT NULL,
    end_date            DATE           NULL,
    next_execution_date DATE           NOT NULL,
    active              TINYINT(1)     NOT NULL DEFAULT 1,
    created_at          DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_recurring_transactions PRIMARY KEY (id),
    CONSTRAINT fk_recurring_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_recurring_account FOREIGN KEY (account_id) REFERENCES accounts (id) ON DELETE RESTRICT,
    CONSTRAINT fk_recurring_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
    CONSTRAINT fk_recurring_type FOREIGN KEY (transaction_type_id) REFERENCES transaction_types (id) ON DELETE RESTRICT,
    CONSTRAINT fk_recurring_payment_method FOREIGN KEY (payment_method_id) REFERENCES payment_methods (id) ON DELETE RESTRICT,
    CONSTRAINT chk_recurring_amount CHECK (amount > 0.0000),
    CONSTRAINT chk_recurring_frequency CHECK (frequency IN ('DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY')),
    CONSTRAINT chk_recurring_interval CHECK (interval_value >= 1),
    CONSTRAINT chk_recurring_dates CHECK (end_date IS NULL OR end_date >= start_date),
    INDEX idx_recurring_active_next_date (active, next_execution_date),
    INDEX idx_recurring_user_active (user_id, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE recurring_executions (
    id                       BIGINT      NOT NULL AUTO_INCREMENT,
    recurring_transaction_id BIGINT      NOT NULL,
    transaction_id           BIGINT      NULL,
    scheduled_date           DATE        NOT NULL,
    execution_status         VARCHAR(20) NOT NULL,
    error_message            TEXT        NULL,
    executed_at              DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_recurring_executions PRIMARY KEY (id),
    CONSTRAINT fk_recurring_exec_recurring FOREIGN KEY (recurring_transaction_id) REFERENCES recurring_transactions (id) ON DELETE RESTRICT,
    CONSTRAINT fk_recurring_exec_tx FOREIGN KEY (transaction_id) REFERENCES transactions (id) ON DELETE RESTRICT,
    CONSTRAINT uk_recurring_exec_unique_slot UNIQUE (recurring_transaction_id, scheduled_date),
    CONSTRAINT chk_recurring_exec_status CHECK (execution_status IN ('SUCCESS', 'FAILED', 'SKIPPED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notification_preferences (
    id                           BIGINT     NOT NULL AUTO_INCREMENT,
    user_id                      BIGINT     NOT NULL,
    budget_alerts_enabled        TINYINT(1) NOT NULL DEFAULT 1,
    savings_alerts_enabled       TINYINT(1) NOT NULL DEFAULT 1,
    recurring_reminders_enabled  TINYINT(1) NOT NULL DEFAULT 1,
    weekly_summary_enabled       TINYINT(1) NOT NULL DEFAULT 1,
    monthly_summary_enabled      TINYINT(1) NOT NULL DEFAULT 1,
    email_notifications_enabled  TINYINT(1) NOT NULL DEFAULT 1,
    push_notifications_enabled   TINYINT(1) NOT NULL DEFAULT 1,
    recurring_reminder_days_before INT      NOT NULL DEFAULT 2,
    updated_at                   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_notification_preferences PRIMARY KEY (id),
    CONSTRAINT uk_notif_prefs_user UNIQUE (user_id),
    CONSTRAINT fk_notif_prefs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_notif_reminder_days CHECK (recurring_reminder_days_before BETWEEN 0 AND 30)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    user_id           BIGINT       NOT NULL,
    notification_type VARCHAR(40)  NOT NULL,
    title             VARCHAR(140) NOT NULL,
    body              TEXT         NOT NULL,
    reference_entity  VARCHAR(50)  NULL,
    reference_id      BIGINT       NULL,
    is_read           TINYINT(1)   NOT NULL DEFAULT 0,
    read_at           DATETIME(6)  NULL,
    created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_notifications PRIMARY KEY (id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_notif_type CHECK (notification_type IN (
        'BUDGET_50', 'BUDGET_80', 'BUDGET_100', 'BUDGET_EXCEEDED',
        'SAVINGS_MILESTONE', 'SAVINGS_COMPLETED',
        'RECURRING_UPCOMING', 'RECURRING_EXECUTED', 'RECURRING_FAILED',
        'FINANCIAL_SUMMARY', 'SECURITY_ALERT', 'SYSTEM'
    )),
    INDEX idx_notifications_user_read_created (user_id, is_read, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE audit_logs (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NULL,
    entity_name VARCHAR(60)  NOT NULL,
    entity_id   BIGINT       NOT NULL,
    action      VARCHAR(40)  NOT NULL,
    old_values  JSON         NULL,
    new_values  JSON         NULL,
    ip_address  VARCHAR(45)  NULL,
    user_agent  VARCHAR(255) NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_audit_logs PRIMARY KEY (id),
    CONSTRAINT fk_audit_logs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_audit_logs_user_created (user_id, created_at DESC),
    INDEX idx_audit_logs_entity (entity_name, entity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE idempotency_keys (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    user_id         BIGINT       NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    endpoint        VARCHAR(120) NOT NULL,
    request_hash    CHAR(64)     NOT NULL,
    response_status INT          NOT NULL,
    response_body   MEDIUMTEXT   NOT NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    expires_at      DATETIME(6)  NOT NULL,
    CONSTRAINT pk_idempotency_keys PRIMARY KEY (id),
    CONSTRAINT fk_idempotency_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_idempotency_user_key UNIQUE (user_id, idempotency_key),
    INDEX idx_idempotency_expires (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
