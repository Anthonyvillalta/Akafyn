-- ============================================================================
-- V8: Soporte avanzado para operaciones recurrentes quincenales (2 fechas/mes),
-- montos diferenciados por quincena, distribución por porcentaje y fin de mes
-- exacto (28/29/30/31 según calendario).
-- Motor: MySQL 8.0 (InnoDB, utf8mb4_unicode_ci)
-- ============================================================================

ALTER TABLE transacciones_recurrentes
    DROP CHECK chk_recurrentes_frecuencia,
    ADD COLUMN monto_segunda_fecha DECIMAL(19, 4) NULL AFTER monto,
    ADD COLUMN dia_primera_fecha INT NULL AFTER valor_intervalo,
    ADD COLUMN dia_segunda_fecha INT NULL AFTER dia_primera_fecha,
    ADD COLUMN fin_de_mes TINYINT(1) NOT NULL DEFAULT 0 AFTER dia_segunda_fecha,
    ADD COLUMN porcentaje_primera_fecha DECIMAL(5, 2) NULL AFTER fin_de_mes,
    ADD CONSTRAINT chk_recurrentes_frecuencia CHECK (frecuencia IN ('DAILY', 'WEEKLY', 'SEMI_MONTHLY', 'MONTHLY', 'YEARLY')),
    ADD CONSTRAINT chk_recurrentes_monto_segunda CHECK (monto_segunda_fecha IS NULL OR monto_segunda_fecha > 0.0000),
    ADD CONSTRAINT chk_recurrentes_dia_primera CHECK (dia_primera_fecha IS NULL OR dia_primera_fecha BETWEEN 1 AND 31),
    ADD CONSTRAINT chk_recurrentes_dia_segunda CHECK (dia_segunda_fecha IS NULL OR dia_segunda_fecha BETWEEN 1 AND 31),
    ADD CONSTRAINT chk_recurrentes_porcentaje_primera CHECK (
        porcentaje_primera_fecha IS NULL OR (porcentaje_primera_fecha > 0.00 AND porcentaje_primera_fecha < 100.00)
    );
