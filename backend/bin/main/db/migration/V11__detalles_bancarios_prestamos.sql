-- ============================================================================
-- V11: Campos detallados de préstamos bancarios peruanos (tipo de producto,
-- número de operación, fecha de desembolso, monto financiado, seguro
-- desgravamen, TEM y TCEA).
-- Motor: MySQL 8.0 (InnoDB, utf8mb4_unicode_ci)
-- ============================================================================

ALTER TABLE prestamos
    ADD COLUMN tipo_producto        VARCHAR(60)   NULL AFTER nombre,
    ADD COLUMN numero_operacion     VARCHAR(60)   NULL AFTER tipo_producto,
    ADD COLUMN fecha_desembolso     DATE          NULL AFTER numero_operacion,
    ADD COLUMN monto_financiado     DECIMAL(19,4) NULL AFTER monto_prestado,
    ADD COLUMN seguro_desgravamen   DECIMAL(19,4) NULL AFTER monto_financiado,
    ADD COLUMN tem                  DECIMAL(7,4)  NULL AFTER tea,
    ADD COLUMN tcea                 DECIMAL(7,4)  NULL AFTER tem,
    ADD CONSTRAINT chk_prestamos_monto_financiado CHECK (monto_financiado IS NULL OR monto_financiado > 0),
    ADD CONSTRAINT chk_prestamos_desgravamen CHECK (seguro_desgravamen IS NULL OR seguro_desgravamen >= 0);
