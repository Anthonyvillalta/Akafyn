-- ============================================================================
-- Akafyn V15 (MySQL 8): Intereses, plazos y desembolso en deudas personales
-- ============================================================================

ALTER TABLE deudas_personales
    ADD COLUMN tasa_interes DECIMAL(7, 4) NOT NULL DEFAULT 0.0000 AFTER monto_original,
    ADD COLUMN modalidad_interes VARCHAR(20) NOT NULL DEFAULT 'NONE' AFTER tasa_interes,
    ADD COLUMN cantidad_periodos INT NOT NULL DEFAULT 1 AFTER modalidad_interes,
    ADD COLUMN dias_plazo INT NULL AFTER cantidad_periodos,
    ADD COLUMN monto_interes DECIMAL(19, 4) NOT NULL DEFAULT 0.0000 AFTER dias_plazo,
    ADD COLUMN capital_pendiente DECIMAL(19, 4) NULL AFTER monto_interes,
    ADD COLUMN fecha_inicio DATE NULL AFTER capital_pendiente,
    ADD COLUMN cuenta_desembolso_id BIGINT NULL AFTER notas,
    ADD COLUMN transaccion_desembolso_id BIGINT NULL AFTER cuenta_desembolso_id;

ALTER TABLE deudas_personales
    ADD CONSTRAINT fk_deudas_personales_cuenta_desembolso
        FOREIGN KEY (cuenta_desembolso_id) REFERENCES cuentas (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_deudas_personales_tx_desembolso
        FOREIGN KEY (transaccion_desembolso_id) REFERENCES transacciones (id) ON DELETE SET NULL;
