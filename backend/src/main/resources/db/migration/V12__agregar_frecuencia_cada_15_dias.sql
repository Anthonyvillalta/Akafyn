-- ============================================================================
-- V12: Soporte para operaciones recurrentes cada 15 días (BIWEEKLY / 1 quincena).
-- Mantiene intactas las frecuencias existentes (incluida SEMI_MONTHLY 2/mes).
-- Motor: MySQL 8.0 (InnoDB, utf8mb4_unicode_ci)
-- ============================================================================

ALTER TABLE transacciones_recurrentes
    DROP CHECK chk_recurrentes_frecuencia,
    ADD CONSTRAINT chk_recurrentes_frecuencia CHECK (
        frecuencia IN ('ONCE', 'DAILY', 'WEEKLY', 'BIWEEKLY', 'SEMI_MONTHLY', 'MONTHLY', 'SEMI_ANNUAL', 'YEARLY')
    );
