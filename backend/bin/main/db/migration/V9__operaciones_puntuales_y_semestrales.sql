-- ============================================================================
-- V9: Soporte para operaciones programadas de una sola vez (ONCE) y
-- operaciones semestrales / 2 partes al año (SEMI_ANNUAL: Gratificación, CTS, etc.).
-- Motor: MySQL 8.0 (InnoDB, utf8mb4_unicode_ci)
-- ============================================================================

ALTER TABLE transacciones_recurrentes
    DROP CHECK chk_recurrentes_frecuencia,
    ADD COLUMN mes_primera_fecha INT NULL AFTER dia_primera_fecha,
    ADD COLUMN mes_segunda_fecha INT NULL AFTER dia_segunda_fecha,
    ADD CONSTRAINT chk_recurrentes_frecuencia CHECK (
        frecuencia IN ('ONCE', 'DAILY', 'WEEKLY', 'SEMI_MONTHLY', 'MONTHLY', 'SEMI_ANNUAL', 'YEARLY')
    ),
    ADD CONSTRAINT chk_recurrentes_mes_primera CHECK (mes_primera_fecha IS NULL OR mes_primera_fecha BETWEEN 1 AND 12),
    ADD CONSTRAINT chk_recurrentes_mes_segunda CHECK (mes_segunda_fecha IS NULL OR mes_segunda_fecha BETWEEN 1 AND 12);
