-- ============================================================================
-- V13 (Consolidado TiDB Cloud Serverless / MySQL 8.0 limpio)
-- Crea las 26 tablas finales de Akafyn en español y carga los catálogos base
-- sin cláusulas DROP CHECK ni RENAME COLUMN, 100% compatible con TiDB Serverless.
-- ============================================================================

SET FOREIGN_KEY_CHECKS = 0;

-- 1. usuarios
CREATE TABLE IF NOT EXISTS `usuarios` (
    `id`                       BIGINT       NOT NULL AUTO_INCREMENT,
    `correo_electronico`       VARCHAR(180) NOT NULL,
    `hash_contrasena`          VARCHAR(120) NOT NULL,
    `nombre_completo`          VARCHAR(120) NOT NULL,
    `telefono`                 VARCHAR(30)  NULL,
    `url_avatar`               VARCHAR(500) NULL,
    `moneda_predeterminada`    CHAR(3)      NOT NULL DEFAULT 'PEN',
    `zona_horaria`             VARCHAR(60)  NOT NULL DEFAULT 'America/Lima',
    `preferencia_tema`         VARCHAR(10)  NOT NULL DEFAULT 'LIGHT',
    `estado`                   VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    `intentos_fallidos_acceso` INT          NOT NULL DEFAULT 0,
    `bloqueado_hasta`          DATETIME(6)  NULL,
    `ultimo_acceso_en`         DATETIME(6)  NULL,
    `creado_en`                DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `actualizado_en`           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_usuarios_correo` (`correo_electronico`),
    KEY `idx_usuarios_estado` (`estado`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. dispositivos_usuario
CREATE TABLE IF NOT EXISTS `dispositivos_usuario` (
    `id`                        BIGINT       NOT NULL AUTO_INCREMENT,
    `usuario_id`                BIGINT       NOT NULL,
    `identificador_dispositivo` VARCHAR(128) NOT NULL,
    `nombre_dispositivo`        VARCHAR(120) NOT NULL,
    `plataforma`                VARCHAR(30)  NOT NULL DEFAULT 'ANDROID',
    `version_app`               VARCHAR(30)  NULL,
    `ultima_direccion_ip`       VARCHAR(45)  NULL,
    `ultima_actividad_en`       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `confiable`                 TINYINT(1)   NOT NULL DEFAULT 1,
    `revocado_en`               DATETIME(6)  NULL,
    `creado_en`                 DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `actualizado_en`            DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dispositivos_usuario_identificador` (`usuario_id`, `identificador_dispositivo`),
    KEY `idx_dispositivos_usuario_actividad` (`usuario_id`, `ultima_actividad_en` DESC),
    CONSTRAINT `fk_dispositivos_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. tokens_actualizacion
CREATE TABLE IF NOT EXISTS `tokens_actualizacion` (
    `id`                   BIGINT      NOT NULL AUTO_INCREMENT,
    `usuario_id`           BIGINT      NOT NULL,
    `dispositivo_id`       BIGINT      NULL,
    `hash_token`           CHAR(64)    NOT NULL,
    `familia_id`           CHAR(36)    NOT NULL,
    `expira_en`            DATETIME(6) NOT NULL,
    `revocado_en`          DATETIME(6) NULL,
    `motivo_revocacion`    VARCHAR(80) NULL,
    `reemplazado_por_hash` CHAR(64)    NULL,
    `creado_en`            DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tokens_actualizacion_hash` (`hash_token`),
    KEY `idx_tokens_actualizacion_usuario_activo` (`usuario_id`, `revocado_en`, `expira_en`),
    KEY `idx_tokens_actualizacion_familia` (`familia_id`),
    KEY `fk_tokens_actualizacion_dispositivo` (`dispositivo_id`),
    CONSTRAINT `fk_tokens_actualizacion_dispositivo` FOREIGN KEY (`dispositivo_id`) REFERENCES `dispositivos_usuario` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_tokens_actualizacion_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. codigos_recuperacion
CREATE TABLE IF NOT EXISTS `codigos_recuperacion` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT,
    `usuario_id`  BIGINT      NOT NULL,
    `hash_codigo` CHAR(64)    NOT NULL,
    `expira_en`   DATETIME(6) NOT NULL,
    `intentos`    INT         NOT NULL DEFAULT 0,
    `usado_en`    DATETIME(6) NULL,
    `revocado_en` DATETIME(6) NULL,
    `creado_en`   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    KEY `idx_codigos_recuperacion_usuario_expira` (`usuario_id`, `expira_en` DESC),
    CONSTRAINT `fk_codigos_recuperacion_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. tipos_transaccion
CREATE TABLE IF NOT EXISTS `tipos_transaccion` (
    `id`                        SMALLINT     NOT NULL,
    `codigo`                    VARCHAR(30)  NOT NULL,
    `nombre`                    VARCHAR(60)  NOT NULL,
    `signo_saldo`               TINYINT      NOT NULL,
    `cuenta_en_ingresos_gastos` TINYINT(1)   NOT NULL,
    `descripcion`               VARCHAR(200) NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tipos_transaccion_codigo` (`codigo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. metodos_pago
CREATE TABLE IF NOT EXISTS `metodos_pago` (
    `id`        SMALLINT    NOT NULL AUTO_INCREMENT,
    `codigo`    VARCHAR(30) NOT NULL,
    `nombre`    VARCHAR(60) NOT NULL,
    `activo`    TINYINT(1)  NOT NULL DEFAULT 1,
    `creado_en` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_metodos_pago_codigo` (`codigo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. tipos_cambio
CREATE TABLE IF NOT EXISTS `tipos_cambio` (
    `id`             BIGINT         NOT NULL AUTO_INCREMENT,
    `moneda_origen`  CHAR(3)        NOT NULL,
    `moneda_destino` CHAR(3)        NOT NULL,
    `tasa`           DECIMAL(19, 8) NOT NULL,
    `fuente`         VARCHAR(50)    NOT NULL DEFAULT 'SYSTEM',
    `vigente_desde`  DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `creado_en`      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tipos_cambio_par_fecha` (`moneda_origen`, `moneda_destino`, `vigente_desde`),
    KEY `idx_tipos_cambio_consulta` (`moneda_origen`, `moneda_destino`, `vigente_desde` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. categorias
CREATE TABLE IF NOT EXISTS `categorias` (
    `id`                  BIGINT      NOT NULL AUTO_INCREMENT,
    `usuario_id`          BIGINT      NULL,
    `alcance_propietario` BIGINT      GENERATED ALWAYS AS (COALESCE(`usuario_id`, 0)) STORED,
    `nombre`              VARCHAR(80) NOT NULL,
    `tipo_flujo`          VARCHAR(20) NOT NULL,
    `nombre_icono`        VARCHAR(50) NOT NULL DEFAULT 'category',
    `color_hex`           CHAR(7)     NOT NULL DEFAULT '#FF6B00',
    `es_sistema`          TINYINT(1)  NOT NULL DEFAULT 0,
    `activo`              TINYINT(1)  NOT NULL DEFAULT 1,
    `creado_en`           DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `actualizado_en`      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_categorias_alcance_flujo_nombre` (`alcance_propietario`, `tipo_flujo`, `nombre`),
    KEY `idx_categorias_usuario_flujo_activo` (`usuario_id`, `tipo_flujo`, `activo`),
    CONSTRAINT `fk_categorias_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. cuentas
CREATE TABLE IF NOT EXISTS `cuentas` (
    `id`                     BIGINT         NOT NULL AUTO_INCREMENT,
    `usuario_id`             BIGINT         NOT NULL,
    `nombre`                 VARCHAR(100)   NOT NULL,
    `tipo_cuenta`            VARCHAR(30)    NOT NULL,
    `nombre_institucion`     VARCHAR(100)   NULL,
    `moneda`                 CHAR(3)        NOT NULL DEFAULT 'PEN',
    `saldo_inicial`          DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    `saldo_actual`           DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    `permite_saldo_negativo` TINYINT(1)     NOT NULL DEFAULT 0,
    `color_hex`              CHAR(7)        NOT NULL DEFAULT '#FF6B00',
    `nombre_icono`           VARCHAR(50)    NOT NULL DEFAULT 'account_balance_wallet',
    `estado`                 VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    `version`                BIGINT         NOT NULL DEFAULT 0,
    `creado_en`              DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `actualizado_en`         DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_cuentas_usuario_nombre` (`usuario_id`, `nombre`),
    KEY `idx_cuentas_usuario_estado` (`usuario_id`, `estado`),
    KEY `idx_cuentas_usuario_moneda` (`usuario_id`, `moneda`),
    CONSTRAINT `fk_cuentas_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. transferencias
CREATE TABLE IF NOT EXISTS `transferencias` (
    `id`                     BIGINT         NOT NULL AUTO_INCREMENT,
    `usuario_id`             BIGINT         NOT NULL,
    `cuenta_origen_id`       BIGINT         NOT NULL,
    `cuenta_destino_id`      BIGINT         NOT NULL,
    `grupo_transferencia_id` CHAR(36)       NOT NULL,
    `monto_origen`           DECIMAL(19, 4) NOT NULL,
    `moneda_origen`          CHAR(3)        NOT NULL,
    `monto_destino`          DECIMAL(19, 4) NOT NULL,
    `moneda_destino`         CHAR(3)        NOT NULL,
    `tipo_cambio`            DECIMAL(19, 8) NOT NULL DEFAULT 1.00000000,
    `descripcion`            VARCHAR(200)   NULL,
    `fecha_transferencia`    DATETIME(6)    NOT NULL,
    `estado`                 VARCHAR(20)    NOT NULL DEFAULT 'CONFIRMED',
    `anulado_en`             DATETIME(6)    NULL,
    `motivo_anulacion`       VARCHAR(255)   NULL,
    `creado_en`              DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `actualizado_en`         DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_transferencias_grupo` (`grupo_transferencia_id`),
    KEY `idx_transferencias_usuario_fecha` (`usuario_id`, `fecha_transferencia` DESC),
    KEY `idx_transferencias_cuenta_origen` (`cuenta_origen_id`, `fecha_transferencia` DESC),
    KEY `idx_transferencias_cuenta_destino` (`cuenta_destino_id`, `fecha_transferencia` DESC),
    CONSTRAINT `fk_transferencias_cuenta_destino` FOREIGN KEY (`cuenta_destino_id`) REFERENCES `cuentas` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_transferencias_cuenta_origen` FOREIGN KEY (`cuenta_origen_id`) REFERENCES `cuentas` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_transferencias_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. transacciones
CREATE TABLE IF NOT EXISTS `transacciones` (
    `id`                      BIGINT         NOT NULL AUTO_INCREMENT,
    `usuario_id`              BIGINT         NOT NULL,
    `cuenta_id`               BIGINT         NOT NULL,
    `categoria_id`            BIGINT         NULL,
    `tipo_transaccion_id`     SMALLINT       NOT NULL,
    `metodo_pago_id`          SMALLINT       NULL,
    `transferencia_id`        BIGINT         NULL,
    `transaccion_original_id` BIGINT         NULL,
    `codigo_referencia`       CHAR(36)       NOT NULL,
    `monto`                   DECIMAL(19, 4) NOT NULL,
    `moneda`                  CHAR(3)        NOT NULL,
    `tipo_cambio_a_base`      DECIMAL(19, 8) NOT NULL DEFAULT 1.00000000,
    `monto_base`              DECIMAL(19, 4) NOT NULL,
    `descripcion`             VARCHAR(200)   NOT NULL,
    `origen_o_comercio`       VARCHAR(120)   NULL,
    `notas`                   TEXT           NULL,
    `url_comprobante`         VARCHAR(500)   NULL,
    `tipo_mime_comprobante`   VARCHAR(100)   NULL,
    `fecha_transaccion`       DATETIME(6)    NOT NULL,
    `estado`                  VARCHAR(20)    NOT NULL DEFAULT 'CONFIRMED',
    `anulado_en`              DATETIME(6)    NULL,
    `motivo_anulacion`        VARCHAR(255)   NULL,
    `creado_por`              BIGINT         NOT NULL,
    `actualizado_por`         BIGINT         NULL,
    `creado_en`               DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `actualizado_en`          DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_transacciones_referencia` (`codigo_referencia`),
    KEY `idx_transacciones_usuario_fecha_estado` (`usuario_id`, `fecha_transaccion` DESC, `estado`),
    KEY `idx_transacciones_usuario_cuenta_fecha` (`usuario_id`, `cuenta_id`, `fecha_transaccion` DESC),
    KEY `idx_transacciones_usuario_categoria_fecha` (`usuario_id`, `categoria_id`, `fecha_transaccion` DESC),
    KEY `idx_transacciones_usuario_tipo_fecha` (`usuario_id`, `tipo_transaccion_id`, `fecha_transaccion` DESC),
    KEY `idx_transacciones_transferencia` (`transferencia_id`),
    KEY `idx_transacciones_original` (`transaccion_original_id`),
    KEY `fk_transacciones_cuenta` (`cuenta_id`),
    KEY `fk_transacciones_categoria` (`categoria_id`),
    KEY `fk_transacciones_tipo` (`tipo_transaccion_id`),
    KEY `fk_transacciones_metodo_pago` (`metodo_pago_id`),
    CONSTRAINT `fk_transacciones_categoria` FOREIGN KEY (`categoria_id`) REFERENCES `categorias` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_transacciones_cuenta` FOREIGN KEY (`cuenta_id`) REFERENCES `cuentas` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_transacciones_metodo_pago` FOREIGN KEY (`metodo_pago_id`) REFERENCES `metodos_pago` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_transacciones_original` FOREIGN KEY (`transaccion_original_id`) REFERENCES `transacciones` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_transacciones_tipo` FOREIGN KEY (`tipo_transaccion_id`) REFERENCES `tipos_transaccion` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_transacciones_transferencia` FOREIGN KEY (`transferencia_id`) REFERENCES `transferencias` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_transacciones_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. presupuestos
CREATE TABLE IF NOT EXISTS `presupuestos` (
    `id`                  BIGINT         NOT NULL AUTO_INCREMENT,
    `usuario_id`          BIGINT         NOT NULL,
    `categoria_id`        BIGINT         NULL,
    `nombre`              VARCHAR(100)   NOT NULL,
    `tipo_periodo`        VARCHAR(20)    NOT NULL,
    `monto_presupuestado` DECIMAL(19, 4) NOT NULL,
    `moneda`              CHAR(3)        NOT NULL DEFAULT 'PEN',
    `fecha_inicio`        DATE           NOT NULL,
    `fecha_fin`           DATE           NOT NULL,
    `estado`              VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    `creado_en`           DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `actualizado_en`      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    KEY `idx_presupuestos_usuario_estado_fechas` (`usuario_id`, `estado`, `fecha_inicio`, `fecha_fin`),
    KEY `idx_presupuestos_usuario_categoria` (`usuario_id`, `categoria_id`),
    KEY `fk_presupuestos_categoria` (`categoria_id`),
    CONSTRAINT `fk_presupuestos_categoria` FOREIGN KEY (`categoria_id`) REFERENCES `categorias` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_presupuestos_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. alertas_presupuesto
CREATE TABLE IF NOT EXISTS `alertas_presupuesto` (
    `id`                BIGINT      NOT NULL AUTO_INCREMENT,
    `presupuesto_id`    BIGINT      NOT NULL,
    `porcentaje_umbral` INT         NOT NULL,
    `disparado_en`      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_alertas_presupuesto_umbral` (`presupuesto_id`, `porcentaje_umbral`),
    CONSTRAINT `fk_alertas_presupuesto_presupuesto` FOREIGN KEY (`presupuesto_id`) REFERENCES `presupuestos` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. objetivos_ahorro
CREATE TABLE IF NOT EXISTS `objetivos_ahorro` (
    `id`                  BIGINT         NOT NULL AUTO_INCREMENT,
    `usuario_id`          BIGINT         NOT NULL,
    `cuenta_vinculada_id` BIGINT         NULL,
    `nombre`              VARCHAR(120)   NOT NULL,
    `monto_objetivo`      DECIMAL(19, 4) NOT NULL,
    `monto_actual`        DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    `moneda`              CHAR(3)        NOT NULL DEFAULT 'PEN',
    `fecha_objetivo`      DATE           NULL,
    `nombre_icono`        VARCHAR(50)    NOT NULL DEFAULT 'savings',
    `color_hex`           CHAR(7)        NOT NULL DEFAULT '#FF6B00',
    `estado`              VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    `completado_en`       DATETIME(6)    NULL,
    `version`             BIGINT         NOT NULL DEFAULT 0,
    `creado_en`           DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `actualizado_en`      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    KEY `idx_objetivos_ahorro_usuario_estado` (`usuario_id`, `estado`),
    KEY `fk_objetivos_ahorro_cuenta` (`cuenta_vinculada_id`),
    CONSTRAINT `fk_objetivos_ahorro_cuenta` FOREIGN KEY (`cuenta_vinculada_id`) REFERENCES `cuentas` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_objetivos_ahorro_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. aportes_ahorro
CREATE TABLE IF NOT EXISTS `aportes_ahorro` (
    `id`                 BIGINT         NOT NULL AUTO_INCREMENT,
    `objetivo_ahorro_id` BIGINT         NOT NULL,
    `cuenta_id`          BIGINT         NOT NULL,
    `transaccion_id`     BIGINT         NOT NULL,
    `tipo_movimiento`    VARCHAR(20)    NOT NULL,
    `monto`              DECIMAL(19, 4) NOT NULL,
    `notas`              VARCHAR(255)   NULL,
    `aportado_en`        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_aportes_ahorro_transaccion` (`transaccion_id`),
    KEY `idx_aportes_ahorro_objetivo_fecha` (`objetivo_ahorro_id`, `aportado_en` DESC),
    KEY `fk_aportes_ahorro_cuenta` (`cuenta_id`),
    CONSTRAINT `fk_aportes_ahorro_cuenta` FOREIGN KEY (`cuenta_id`) REFERENCES `cuentas` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_aportes_ahorro_objetivo` FOREIGN KEY (`objetivo_ahorro_id`) REFERENCES `objetivos_ahorro` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_aportes_ahorro_transaccion` FOREIGN KEY (`transaccion_id`) REFERENCES `transacciones` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 16. transacciones_recurrentes
CREATE TABLE IF NOT EXISTS `transacciones_recurrentes` (
    `id`                       BIGINT         NOT NULL AUTO_INCREMENT,
    `usuario_id`               BIGINT         NOT NULL,
    `cuenta_id`                BIGINT         NOT NULL,
    `categoria_id`             BIGINT         NOT NULL,
    `tipo_transaccion_id`      SMALLINT       NOT NULL,
    `metodo_pago_id`           SMALLINT       NULL,
    `titulo`                   VARCHAR(120)   NOT NULL,
    `descripcion`              VARCHAR(200)   NULL,
    `monto`                    DECIMAL(19, 4) NOT NULL,
    `monto_segunda_fecha`      DECIMAL(19, 4) NULL,
    `moneda`                   CHAR(3)        NOT NULL DEFAULT 'PEN',
    `frecuencia`               VARCHAR(20)    NOT NULL,
    `valor_intervalo`          INT            NOT NULL DEFAULT 1,
    `dia_primera_fecha`        INT            NULL,
    `mes_primera_fecha`        INT            NULL,
    `dia_segunda_fecha`        INT            NULL,
    `mes_segunda_fecha`        INT            NULL,
    `fin_de_mes`               TINYINT(1)     NOT NULL DEFAULT 0,
    `porcentaje_primera_fecha` DECIMAL(5, 2)  NULL,
    `fecha_inicio`             DATE           NOT NULL,
    `fecha_fin`                DATE           NULL,
    `proxima_fecha_ejecucion`  DATE           NOT NULL,
    `activo`                   TINYINT(1)     NOT NULL DEFAULT 1,
    `creado_en`                DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `actualizado_en`           DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    KEY `idx_recurrentes_activo_proxima_fecha` (`activo`, `proxima_fecha_ejecucion`),
    KEY `idx_recurrentes_usuario_activo` (`usuario_id`, `activo`),
    KEY `fk_recurrentes_cuenta` (`cuenta_id`),
    KEY `fk_recurrentes_categoria` (`categoria_id`),
    KEY `fk_recurrentes_tipo` (`tipo_transaccion_id`),
    KEY `fk_recurrentes_metodo_pago` (`metodo_pago_id`),
    CONSTRAINT `fk_recurrentes_categoria` FOREIGN KEY (`categoria_id`) REFERENCES `categorias` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_recurrentes_cuenta` FOREIGN KEY (`cuenta_id`) REFERENCES `cuentas` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_recurrentes_metodo_pago` FOREIGN KEY (`metodo_pago_id`) REFERENCES `metodos_pago` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_recurrentes_tipo` FOREIGN KEY (`tipo_transaccion_id`) REFERENCES `tipos_transaccion` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_recurrentes_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 17. ejecuciones_recurrentes
CREATE TABLE IF NOT EXISTS `ejecuciones_recurrentes` (
    `id`                        BIGINT      NOT NULL AUTO_INCREMENT,
    `transaccion_recurrente_id` BIGINT      NOT NULL,
    `transaccion_id`            BIGINT      NULL,
    `fecha_programada`          DATE        NOT NULL,
    `estado_ejecucion`          VARCHAR(20) NOT NULL,
    `mensaje_error`             TEXT        NULL,
    `ejecutado_en`              DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ejecuciones_recurrentes_turno` (`transaccion_recurrente_id`, `fecha_programada`),
    KEY `fk_ejecuciones_recurrentes_transaccion` (`transaccion_id`),
    CONSTRAINT `fk_ejecuciones_recurrentes_programacion` FOREIGN KEY (`transaccion_recurrente_id`) REFERENCES `transacciones_recurrentes` (`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_ejecuciones_recurrentes_transaccion` FOREIGN KEY (`transaccion_id`) REFERENCES `transacciones` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 18. preferencias_notificacion
CREATE TABLE IF NOT EXISTS `preferencias_notificacion` (
    `id`                                BIGINT      NOT NULL AUTO_INCREMENT,
    `usuario_id`                        BIGINT      NOT NULL,
    `alertas_presupuesto_activas`       TINYINT(1)  NOT NULL DEFAULT 1,
    `alertas_ahorro_activas`            TINYINT(1)  NOT NULL DEFAULT 1,
    `alertas_saldo_negativo_activas`    TINYINT(1)  NOT NULL DEFAULT 1,
    `recordatorios_recurrentes_activos` TINYINT(1)  NOT NULL DEFAULT 1,
    `alertas_creditos_activas`          TINYINT(1)  NOT NULL DEFAULT 1,
    `resumen_semanal_activo`            TINYINT(1)  NOT NULL DEFAULT 1,
    `resumen_mensual_activo`            TINYINT(1)  NOT NULL DEFAULT 1,
    `notificaciones_correo_activas`     TINYINT(1)  NOT NULL DEFAULT 1,
    `notificaciones_push_activas`       TINYINT(1)  NOT NULL DEFAULT 1,
    `dias_aviso_recurrente`             INT         NOT NULL DEFAULT 1,
    `actualizado_en`                    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_preferencias_notificacion_usuario` (`usuario_id`),
    CONSTRAINT `fk_preferencias_notificacion_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 19. notificaciones
CREATE TABLE IF NOT EXISTS `notificaciones` (
    `id`                 BIGINT       NOT NULL AUTO_INCREMENT,
    `usuario_id`         BIGINT       NOT NULL,
    `tipo_notificacion`  VARCHAR(40)  NOT NULL,
    `titulo`             VARCHAR(140) NOT NULL,
    `cuerpo`             TEXT         NOT NULL,
    `entidad_referencia` VARCHAR(50)  NULL,
    `referencia_id`      BIGINT       NULL,
    `leida`              TINYINT(1)   NOT NULL DEFAULT 0,
    `leida_en`           DATETIME(6)  NULL,
    `creado_en`          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    KEY `idx_notificaciones_usuario_leida_creado` (`usuario_id`, `leida`, `creado_en` DESC),
    CONSTRAINT `fk_notificaciones_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 20. registros_auditoria
CREATE TABLE IF NOT EXISTS `registros_auditoria` (
    `id`                 BIGINT       NOT NULL AUTO_INCREMENT,
    `usuario_id`         BIGINT       NULL,
    `nombre_entidad`     VARCHAR(60)  NOT NULL,
    `entidad_id`         BIGINT       NOT NULL,
    `accion`             VARCHAR(40)  NOT NULL,
    `valores_anteriores` JSON         NULL,
    `valores_nuevos`     JSON         NULL,
    `direccion_ip`       VARCHAR(45)  NULL,
    `agente_usuario`     VARCHAR(255) NULL,
    `creado_en`          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    KEY `idx_registros_auditoria_usuario_creado` (`usuario_id`, `creado_en` DESC),
    KEY `idx_registros_auditoria_entidad` (`nombre_entidad`, `entidad_id`),
    CONSTRAINT `fk_registros_auditoria_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 21. claves_idempotencia
CREATE TABLE IF NOT EXISTS `claves_idempotencia` (
    `id`                 BIGINT       NOT NULL AUTO_INCREMENT,
    `usuario_id`         BIGINT       NOT NULL,
    `clave_idempotencia` VARCHAR(100) NOT NULL,
    `ruta_endpoint`      VARCHAR(120) NOT NULL,
    `hash_solicitud`     CHAR(64)     NOT NULL,
    `estado_respuesta`   INT          NOT NULL,
    `cuerpo_respuesta`   MEDIUMTEXT   NOT NULL,
    `creado_en`          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `expira_en`          DATETIME(6)  NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_claves_idempotencia_usuario_clave` (`usuario_id`, `clave_idempotencia`),
    KEY `idx_claves_idempotencia_expira` (`expira_en`),
    CONSTRAINT `fk_claves_idempotencia_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 22. prestamos
CREATE TABLE IF NOT EXISTS `prestamos` (
    `id`                 BIGINT         NOT NULL AUTO_INCREMENT,
    `usuario_id`         BIGINT         NOT NULL,
    `entidad`            VARCHAR(80)    NOT NULL,
    `nombre`             VARCHAR(120)   NOT NULL,
    `tipo_producto`      VARCHAR(60)    NULL,
    `numero_operacion`   VARCHAR(60)    NULL,
    `fecha_desembolso`   DATE           NULL,
    `moneda`             CHAR(3)        NOT NULL DEFAULT 'PEN',
    `monto_prestado`     DECIMAL(19, 4) NOT NULL,
    `monto_financiado`   DECIMAL(19, 4) NULL,
    `seguro_desgravamen` DECIMAL(19, 4) NULL,
    `total_cuotas`       INT            NOT NULL,
    `cuotas_pagadas`     INT            NOT NULL DEFAULT 0,
    `cuota_mensual`      DECIMAL(19, 4) NOT NULL,
    `tea`                DECIMAL(7, 4)  NULL,
    `tem`                DECIMAL(7, 4)  NULL,
    `tcea`               DECIMAL(7, 4)  NULL,
    `dia_pago`           INT            NOT NULL,
    `proxima_fecha_pago` DATE           NOT NULL,
    `saldo_pendiente`    DECIMAL(19, 4) NOT NULL,
    `total_pagado`       DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    `color_hex`          CHAR(7)        NOT NULL DEFAULT '#0047BA',
    `notas`              VARCHAR(255)   NULL,
    `estado`             VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    `creado_en`          DATETIME(6)    NOT NULL,
    `actualizado_en`     DATETIME(6)    NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_prestamos_usuario_estado` (`usuario_id`, `estado`, `proxima_fecha_pago`),
    CONSTRAINT `fk_prestamos_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 23. prestamo_pagos
CREATE TABLE IF NOT EXISTS `prestamo_pagos` (
    `id`             BIGINT         NOT NULL AUTO_INCREMENT,
    `prestamo_id`    BIGINT         NOT NULL,
    `usuario_id`     BIGINT         NOT NULL,
    `cuenta_id`      BIGINT         NOT NULL,
    `transaccion_id` BIGINT         NULL,
    `numero_cuota`   INT            NULL,
    `tipo_pago`      VARCHAR(25)    NOT NULL DEFAULT 'INSTALLMENT',
    `monto`          DECIMAL(19, 4) NOT NULL,
    `moneda`         CHAR(3)        NOT NULL,
    `notas`          VARCHAR(255)   NULL,
    `pagado_en`      DATETIME(6)    NOT NULL,
    PRIMARY KEY (`id`),
    KEY `fk_prestamo_pagos_usuario` (`usuario_id`),
    KEY `fk_prestamo_pagos_cuenta` (`cuenta_id`),
    KEY `fk_prestamo_pagos_tx` (`transaccion_id`),
    KEY `idx_prestamo_pagos_prestamo` (`prestamo_id`, `pagado_en` DESC),
    CONSTRAINT `fk_prestamo_pagos_cuenta` FOREIGN KEY (`cuenta_id`) REFERENCES `cuentas` (`id`),
    CONSTRAINT `fk_prestamo_pagos_prestamo` FOREIGN KEY (`prestamo_id`) REFERENCES `prestamos` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_prestamo_pagos_tx` FOREIGN KEY (`transaccion_id`) REFERENCES `transacciones` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_prestamo_pagos_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 24. tarjetas_credito
CREATE TABLE IF NOT EXISTS `tarjetas_credito` (
    `id`             BIGINT         NOT NULL AUTO_INCREMENT,
    `usuario_id`     BIGINT         NOT NULL,
    `emisor`         VARCHAR(80)    NOT NULL,
    `nombre`         VARCHAR(120)   NOT NULL,
    `ultimos_cuatro` CHAR(4)        NULL,
    `moneda`         CHAR(3)        NOT NULL DEFAULT 'PEN',
    `linea_credito`  DECIMAL(19, 4) NOT NULL,
    `deuda_actual`   DECIMAL(19, 4) NOT NULL DEFAULT 0.0000,
    `dia_cierre`     INT            NOT NULL,
    `dia_pago`       INT            NOT NULL,
    `tea`            DECIMAL(7, 4)  NULL,
    `color_hex`      CHAR(7)        NOT NULL DEFAULT '#059669',
    `estado`         VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    `creado_en`      DATETIME(6)    NOT NULL,
    `actualizado_en` DATETIME(6)    NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_tarjetas_usuario_estado` (`usuario_id`, `estado`),
    CONSTRAINT `fk_tarjetas_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 25. tarjeta_compras
CREATE TABLE IF NOT EXISTS `tarjeta_compras` (
    `id`              BIGINT         NOT NULL AUTO_INCREMENT,
    `tarjeta_id`      BIGINT         NOT NULL,
    `usuario_id`      BIGINT         NOT NULL,
    `categoria_id`    BIGINT         NULL,
    `comercio`        VARCHAR(120)   NOT NULL,
    `descripcion`     VARCHAR(200)   NOT NULL,
    `monto_total`     DECIMAL(19, 4) NOT NULL,
    `total_cuotas`    INT            NOT NULL DEFAULT 1,
    `cuotas_pagadas`  INT            NOT NULL DEFAULT 0,
    `cuota_mensual`   DECIMAL(19, 4) NOT NULL,
    `tea`             DECIMAL(7, 4)  NULL,
    `saldo_pendiente` DECIMAL(19, 4) NOT NULL,
    `fecha_compra`    DATE           NOT NULL,
    `estado`          VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    `notas`           VARCHAR(255)   NULL,
    `creado_en`       DATETIME(6)    NOT NULL,
    PRIMARY KEY (`id`),
    KEY `fk_tarjeta_compras_usuario` (`usuario_id`),
    KEY `fk_tarjeta_compras_categoria` (`categoria_id`),
    KEY `idx_tarjeta_compras_tarjeta_estado` (`tarjeta_id`, `estado`, `fecha_compra` DESC),
    CONSTRAINT `fk_tarjeta_compras_categoria` FOREIGN KEY (`categoria_id`) REFERENCES `categorias` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_tarjeta_compras_tarjeta` FOREIGN KEY (`tarjeta_id`) REFERENCES `tarjetas_credito` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_tarjeta_compras_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 26. tarjeta_pagos
CREATE TABLE IF NOT EXISTS `tarjeta_pagos` (
    `id`             BIGINT         NOT NULL AUTO_INCREMENT,
    `tarjeta_id`     BIGINT         NOT NULL,
    `usuario_id`     BIGINT         NOT NULL,
    `cuenta_id`      BIGINT         NOT NULL,
    `transaccion_id` BIGINT         NULL,
    `monto`          DECIMAL(19, 4) NOT NULL,
    `moneda`         CHAR(3)        NOT NULL,
    `notas`          VARCHAR(255)   NULL,
    `pagado_en`      DATETIME(6)    NOT NULL,
    PRIMARY KEY (`id`),
    KEY `fk_tarjeta_pagos_usuario` (`usuario_id`),
    KEY `fk_tarjeta_pagos_cuenta` (`cuenta_id`),
    KEY `fk_tarjeta_pagos_tx` (`transaccion_id`),
    KEY `idx_tarjeta_pagos_tarjeta` (`tarjeta_id`, `pagado_en` DESC),
    CONSTRAINT `fk_tarjeta_pagos_cuenta` FOREIGN KEY (`cuenta_id`) REFERENCES `cuentas` (`id`),
    CONSTRAINT `fk_tarjeta_pagos_tarjeta` FOREIGN KEY (`tarjeta_id`) REFERENCES `tarjetas_credito` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_tarjeta_pagos_tx` FOREIGN KEY (`transaccion_id`) REFERENCES `transacciones` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_tarjeta_pagos_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- Catálogos iniciales (Mercado Peruano - PEN) y Tipos de Cambio Base
-- ============================================================================

INSERT IGNORE INTO `tipos_transaccion` (`id`, `codigo`, `nombre`, `signo_saldo`, `cuenta_en_ingresos_gastos`, `descripcion`) VALUES
(1, 'INCOME',               'Ingreso',                       1, 1, 'Entrada de dinero que incrementa ingresos globales y saldo de cuenta'),
(2, 'EXPENSE',              'Gasto',                        -1, 1, 'Salida de dinero que incrementa gastos globales y reduce saldo de cuenta'),
(3, 'TRANSFER_OUT',         'Transferencia Saliente',       -1, 0, 'Salida por transferencia entre cuentas propias (excluida de gasto global)'),
(4, 'TRANSFER_IN',          'Transferencia Entrante',        1, 0, 'Entrada por transferencia entre cuentas propias (excluida de ingreso global)'),
(5, 'SAVINGS_CONTRIBUTION', 'Aporte a Objetivo de Ahorro',  -1, 0, 'Reserva hacia meta de ahorro desde cuenta (sin duplicar patrimonio)'),
(6, 'SAVINGS_WITHDRAWAL',   'Retiro de Objetivo de Ahorro',  1, 0, 'Retorno de fondos desde meta de ahorro hacia cuenta'),
(7, 'REVERSAL_CREDIT',      'Reverso Crédito',               1, 0, 'Contrapartida positiva por anulación de cargo/gasto'),
(8, 'REVERSAL_DEBIT',       'Reverso Débito',               -1, 0, 'Contrapartida negativa por anulación de abono/ingreso');

INSERT IGNORE INTO `metodos_pago` (`codigo`, `nombre`, `activo`) VALUES
('CASH',           'Efectivo',                       1),
('DEBIT_CARD',     'Tarjeta de Débito',              1),
('CREDIT_CARD',    'Tarjeta de Crédito',             1),
('BANK_TRANSFER',  'Transferencia Bancaria',         1),
('DIGITAL_WALLET', 'Billetera Digital (Yape/Plin)',  1),
('OTHER',          'Otro',                           1);

INSERT IGNORE INTO `categorias` (`usuario_id`, `nombre`, `tipo_flujo`, `nombre_icono`, `color_hex`, `es_sistema`, `activo`) VALUES
(NULL, 'Sueldo',          'INCOME',  'payments',          '#10B981', 1, 1),
(NULL, 'Negocio',         'INCOME',  'storefront',        '#14B8A6', 1, 1),
(NULL, 'Freelance',       'INCOME',  'laptop_mac',        '#3B82F6', 1, 1),
(NULL, 'Inversiones',     'INCOME',  'trending_up',       '#8B5CF6', 1, 1),
(NULL, 'Alquileres',      'INCOME',  'apartment',         '#06B6D4', 1, 1),
(NULL, 'Otros ingresos',  'INCOME',  'add_circle',        '#22C55E', 1, 1),
(NULL, 'Alimentación',    'EXPENSE', 'restaurant',        '#FF6B00', 1, 1),
(NULL, 'Transporte',      'EXPENSE', 'directions_car',    '#F59E0B', 1, 1),
(NULL, 'Vivienda',        'EXPENSE', 'home',              '#EC4899', 1, 1),
(NULL, 'Servicios',       'EXPENSE', 'bolt',              '#EAB308', 1, 1),
(NULL, 'Educación',       'EXPENSE', 'school',            '#6366F1', 1, 1),
(NULL, 'Salud',           'EXPENSE', 'medical_services',  '#EF4444', 1, 1),
(NULL, 'Entretenimiento', 'EXPENSE', 'movie',             '#A855F7', 1, 1),
(NULL, 'Compras',         'EXPENSE', 'shopping_bag',      '#FB923C', 1, 1),
(NULL, 'Deudas',          'EXPENSE', 'credit_card',       '#DC2626', 1, 1),
(NULL, 'Suscripciones',   'EXPENSE', 'subscriptions',     '#0EA5E9', 1, 1),
(NULL, 'Otros',           'EXPENSE', 'more_horiz',        '#6B7280', 1, 1);

INSERT IGNORE INTO `tipos_cambio` (`moneda_origen`, `moneda_destino`, `tasa`, `fuente`, `vigente_desde`) VALUES
('USD', 'PEN', 3.75000000, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000'),
('PEN', 'USD', 0.26666667, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000'),
('EUR', 'PEN', 4.05000000, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000'),
('PEN', 'EUR', 0.24691358, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000'),
('EUR', 'USD', 1.08000000, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000'),
('USD', 'EUR', 0.92592593, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000');
