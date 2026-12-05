-- ============================================================================
-- Akafyn V15 (TiDB Cloud Serverless): Intereses, plazos y desembolso en deudas personales
-- Sin CHECK constraints para compatibilidad estricta con TiDB Cloud Serverless.
-- ============================================================================

ALTER TABLE deudas_personales
    ADD COLUMN tasa_interes DECIMAL(7, 4) NOT NULL DEFAULT 0.0000;

ALTER TABLE deudas_personales
    ADD COLUMN modalidad_interes VARCHAR(20) NOT NULL DEFAULT 'NONE';

ALTER TABLE deudas_personales
    ADD COLUMN cantidad_periodos INT NOT NULL DEFAULT 1;

ALTER TABLE deudas_personales
    ADD COLUMN dias_plazo INT NULL;

ALTER TABLE deudas_personales
    ADD COLUMN monto_interes DECIMAL(19, 4) NOT NULL DEFAULT 0.0000;

ALTER TABLE deudas_personales
    ADD COLUMN capital_pendiente DECIMAL(19, 4) NULL;

ALTER TABLE deudas_personales
    ADD COLUMN fecha_inicio DATE NULL;

ALTER TABLE deudas_personales
    ADD COLUMN cuenta_desembolso_id BIGINT NULL;

ALTER TABLE deudas_personales
    ADD COLUMN transaccion_desembolso_id BIGINT NULL;
