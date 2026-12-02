-- ============================================================================
-- V2: Cuentas Financieras, Categorías y Catálogos Base
-- Precisión Monetaria: DECIMAL(19,4) | Tipos de Cambio: DECIMAL(19,8)
-- ============================================================================

CREATE TABLE accounts (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    user_id          BIGINT         NOT NULL,
    name             VARCHAR(100)   NOT NULL,
    account_type     VARCHAR(30)    NOT NULL,
    institution_name VARCHAR(100)   NULL,
    currency         CHAR(3)        NOT NULL DEFAULT 'PEN',
    initial_balance  DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    current_balance  DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    allow_negative   TINYINT(1)     NOT NULL DEFAULT 0,
    color_hex        CHAR(7)        NOT NULL DEFAULT '#FF6B00',
    icon_name        VARCHAR(50)    NOT NULL DEFAULT 'account_balance_wallet',
    status           VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    version          BIGINT         NOT NULL DEFAULT 0,
    created_at       DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_accounts PRIMARY KEY (id),
    CONSTRAINT fk_accounts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT uk_accounts_user_name UNIQUE (user_id, name),
    CONSTRAINT chk_accounts_type CHECK (account_type IN ('CASH', 'SAVINGS', 'CHECKING', 'BANK', 'DIGITAL_WALLET', 'OTHER')),
    CONSTRAINT chk_accounts_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT chk_accounts_no_negative_when_disallowed CHECK (allow_negative = 1 OR current_balance >= 0.0000),
    CONSTRAINT chk_accounts_initial_no_negative CHECK (allow_negative = 1 OR initial_balance >= 0.0000),
    INDEX idx_accounts_user_status (user_id, status),
    INDEX idx_accounts_user_currency (user_id, currency)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE categories (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    user_id     BIGINT      NULL,
    owner_scope BIGINT      GENERATED ALWAYS AS (COALESCE(user_id, 0)) STORED,
    name        VARCHAR(80) NOT NULL,
    flow_type   VARCHAR(20) NOT NULL,
    icon_name   VARCHAR(50) NOT NULL DEFAULT 'category',
    color_hex   CHAR(7)     NOT NULL DEFAULT '#FF6B00',
    is_system   TINYINT(1)  NOT NULL DEFAULT 0,
    active      TINYINT(1)  NOT NULL DEFAULT 1,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_categories PRIMARY KEY (id),
    CONSTRAINT fk_categories_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT uk_categories_scope_flow_name UNIQUE (owner_scope, flow_type, name),
    CONSTRAINT chk_categories_flow_type CHECK (flow_type IN ('INCOME', 'EXPENSE')),
    CONSTRAINT chk_categories_system_scope CHECK ((is_system = 1 AND user_id IS NULL) OR (is_system = 0 AND user_id IS NOT NULL)),
    INDEX idx_categories_user_flow_active (user_id, flow_type, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE transaction_types (
    id                       SMALLINT     NOT NULL,
    code                     VARCHAR(30)  NOT NULL,
    name                     VARCHAR(60)  NOT NULL,
    balance_sign             TINYINT      NOT NULL,
    counts_in_income_expense TINYINT(1)   NOT NULL,
    description              VARCHAR(200) NULL,
    CONSTRAINT pk_transaction_types PRIMARY KEY (id),
    CONSTRAINT uk_transaction_types_code UNIQUE (code),
    CONSTRAINT chk_transaction_types_sign CHECK (balance_sign IN (-1, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payment_methods (
    id         SMALLINT    NOT NULL AUTO_INCREMENT,
    code       VARCHAR(30) NOT NULL,
    name       VARCHAR(60) NOT NULL,
    active     TINYINT(1)  NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_payment_methods PRIMARY KEY (id),
    CONSTRAINT uk_payment_methods_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE exchange_rates (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    base_currency   CHAR(3)        NOT NULL,
    target_currency CHAR(3)        NOT NULL,
    rate            DECIMAL(19, 8) NOT NULL,
    source          VARCHAR(50)    NOT NULL DEFAULT 'SYSTEM',
    effective_at    DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    created_at      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_exchange_rates PRIMARY KEY (id),
    CONSTRAINT chk_exchange_rates_positive CHECK (rate > 0.00000000),
    CONSTRAINT chk_exchange_rates_diff_currencies CHECK (base_currency <> target_currency),
    CONSTRAINT uk_exchange_rates_pair_time UNIQUE (base_currency, target_currency, effective_at),
    INDEX idx_exchange_rates_lookup (base_currency, target_currency, effective_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
