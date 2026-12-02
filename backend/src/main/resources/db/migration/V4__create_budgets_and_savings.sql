-- ============================================================================
-- V4: Presupuestos, Alertas de Umbral, Objetivos de Ahorro y Aportes
-- ============================================================================

CREATE TABLE budgets (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    user_id         BIGINT         NOT NULL,
    category_id     BIGINT         NULL,
    name            VARCHAR(100)   NOT NULL,
    period_type     VARCHAR(20)    NOT NULL,
    budgeted_amount DECIMAL(19, 4) NOT NULL,
    currency        CHAR(3)        NOT NULL DEFAULT 'PEN',
    start_date      DATE           NOT NULL,
    end_date        DATE           NOT NULL,
    status          VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    created_at      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_budgets PRIMARY KEY (id),
    CONSTRAINT fk_budgets_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_budgets_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
    CONSTRAINT chk_budgets_period_type CHECK (period_type IN ('WEEKLY', 'MONTHLY', 'CUSTOM')),
    CONSTRAINT chk_budgets_amount CHECK (budgeted_amount > 0.0000),
    CONSTRAINT chk_budgets_dates CHECK (end_date >= start_date),
    CONSTRAINT chk_budgets_status CHECK (status IN ('ACTIVE', 'CLOSED', 'ARCHIVED')),
    INDEX idx_budgets_user_status_dates (user_id, status, start_date, end_date),
    INDEX idx_budgets_user_category (user_id, category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE budget_alert_logs (
    id                BIGINT      NOT NULL AUTO_INCREMENT,
    budget_id         BIGINT      NOT NULL,
    threshold_percent INT         NOT NULL,
    triggered_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_budget_alert_logs PRIMARY KEY (id),
    CONSTRAINT fk_budget_alerts_budget FOREIGN KEY (budget_id) REFERENCES budgets (id) ON DELETE CASCADE,
    CONSTRAINT uk_budget_alerts_budget_threshold UNIQUE (budget_id, threshold_percent),
    CONSTRAINT chk_budget_alert_threshold CHECK (threshold_percent IN (50, 80, 100, 101))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE savings_goals (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    user_id           BIGINT         NOT NULL,
    linked_account_id BIGINT         NULL,
    name              VARCHAR(120)   NOT NULL,
    target_amount     DECIMAL(19, 4) NOT NULL,
    current_amount    DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    currency          CHAR(3)        NOT NULL DEFAULT 'PEN',
    target_date       DATE           NULL,
    icon_name         VARCHAR(50)    NOT NULL DEFAULT 'savings',
    color_hex         CHAR(7)        NOT NULL DEFAULT '#FF6B00',
    status            VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    completed_at      DATETIME(6)    NULL,
    version           BIGINT         NOT NULL DEFAULT 0,
    created_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_savings_goals PRIMARY KEY (id),
    CONSTRAINT fk_savings_goals_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_savings_goals_account FOREIGN KEY (linked_account_id) REFERENCES accounts (id) ON DELETE RESTRICT,
    CONSTRAINT chk_savings_goals_target CHECK (target_amount > 0.0000),
    CONSTRAINT chk_savings_goals_current CHECK (current_amount >= 0.0000),
    CONSTRAINT chk_savings_goals_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED')),
    INDEX idx_savings_goals_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE savings_contributions (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    savings_goal_id BIGINT         NOT NULL,
    account_id      BIGINT         NOT NULL,
    transaction_id  BIGINT         NOT NULL,
    movement_kind   VARCHAR(20)    NOT NULL,
    amount          DECIMAL(19, 4) NOT NULL,
    notes           VARCHAR(255)   NULL,
    contributed_at  DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_savings_contributions PRIMARY KEY (id),
    CONSTRAINT uk_savings_contrib_tx UNIQUE (transaction_id),
    CONSTRAINT fk_savings_contrib_goal FOREIGN KEY (savings_goal_id) REFERENCES savings_goals (id) ON DELETE RESTRICT,
    CONSTRAINT fk_savings_contrib_account FOREIGN KEY (account_id) REFERENCES accounts (id) ON DELETE RESTRICT,
    CONSTRAINT fk_savings_contrib_tx FOREIGN KEY (transaction_id) REFERENCES transactions (id) ON DELETE RESTRICT,
    CONSTRAINT chk_savings_contrib_kind CHECK (movement_kind IN ('CONTRIBUTION', 'WITHDRAWAL')),
    CONSTRAINT chk_savings_contrib_amount CHECK (amount > 0.0000),
    INDEX idx_savings_contrib_goal_date (savings_goal_id, contributed_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
