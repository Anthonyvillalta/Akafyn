-- ============================================================================
-- V13: Preferencias avanzadas de alertas push (saldo negativo, pagos de créditos)
-- y nuevos tipos de notificación PAYMENT_UPCOMING y NEGATIVE_BALANCE.
-- Motor: MySQL 8.0 (InnoDB, utf8mb4_unicode_ci)
-- ============================================================================

ALTER TABLE preferencias_notificacion
    ADD COLUMN alertas_saldo_negativo_activas TINYINT(1) NOT NULL DEFAULT 1 AFTER alertas_ahorro_activas,
    ADD COLUMN alertas_creditos_activas TINYINT(1) NOT NULL DEFAULT 1 AFTER recordatorios_recurrentes_activos,
    MODIFY COLUMN dias_aviso_recurrente INT NOT NULL DEFAULT 1;

ALTER TABLE notificaciones
    DROP CHECK chk_notificaciones_tipo,
    ADD CONSTRAINT chk_notificaciones_tipo CHECK (tipo_notificacion IN (
        'BUDGET_50', 'BUDGET_80', 'BUDGET_100', 'BUDGET_EXCEEDED',
        'SAVINGS_MILESTONE', 'SAVINGS_COMPLETED',
        'RECURRING_UPCOMING', 'RECURRING_EXECUTED', 'RECURRING_FAILED',
        'PAYMENT_UPCOMING', 'NEGATIVE_BALANCE',
        'FINANCIAL_SUMMARY', 'SECURITY_ALERT', 'SYSTEM'
    ));
