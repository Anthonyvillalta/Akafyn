-- =============================================================================
-- V14: Módulo de deudas personales ("Me deben / Debo") y abonos parciales
-- 100% compatible con MySQL 8.0 y TiDB Cloud Serverless (sin CHECK constraints)
-- =============================================================================

CREATE TABLE IF NOT EXISTS deudas_personales (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    direccion VARCHAR(20) NOT NULL,
    contraparte VARCHAR(100) NOT NULL,
    telefono VARCHAR(30) NULL,
    concepto VARCHAR(160) NOT NULL,
    moneda CHAR(3) NOT NULL DEFAULT 'PEN',
    monto_original DECIMAL(19, 4) NOT NULL,
    saldo_pendiente DECIMAL(19, 4) NOT NULL,
    fecha_vencimiento DATE NULL,
    notas VARCHAR(255) NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    creado_en DATETIME(6) NOT NULL,
    actualizado_en DATETIME(6) NOT NULL,
    CONSTRAINT fk_deudas_pers_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_deudas_pers_usuario_estado
    ON deudas_personales (usuario_id, estado, fecha_vencimiento);

CREATE TABLE IF NOT EXISTS deuda_personal_abonos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    deuda_id BIGINT NOT NULL,
    usuario_id BIGINT NOT NULL,
    cuenta_id BIGINT NULL,
    transaccion_id BIGINT NULL,
    monto DECIMAL(19, 4) NOT NULL,
    moneda CHAR(3) NOT NULL DEFAULT 'PEN',
    notas VARCHAR(255) NULL,
    pagado_en DATETIME(6) NOT NULL,
    CONSTRAINT fk_deuda_abono_deuda FOREIGN KEY (deuda_id) REFERENCES deudas_personales (id) ON DELETE CASCADE,
    CONSTRAINT fk_deuda_abono_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_deuda_abono_deuda_fecha
    ON deuda_personal_abonos (deuda_id, pagado_en);
