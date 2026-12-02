-- ============================================================================
-- V7: Traducción integral del esquema de base de datos al español
-- Conserva el 100% de los datos existentes (usuarios, cuentas, movimientos).
-- Renombra las 21 tablas, columnas, índices, llaves foráneas y checks.
-- Motor: MySQL 8.0 (InnoDB, utf8mb4_unicode_ci)
-- ============================================================================

-- ----------------------------------------------------------------------------
-- FASE 1: Eliminar llaves foráneas anteriores para permitir renombrado limpio
-- ----------------------------------------------------------------------------
ALTER TABLE user_devices
    DROP FOREIGN KEY fk_user_devices_user;

ALTER TABLE refresh_tokens
    DROP FOREIGN KEY fk_refresh_tokens_user,
    DROP FOREIGN KEY fk_refresh_tokens_device;

ALTER TABLE password_reset_codes
    DROP FOREIGN KEY fk_password_reset_user;

ALTER TABLE accounts
    DROP FOREIGN KEY fk_accounts_user;

ALTER TABLE categories
    DROP FOREIGN KEY fk_categories_user;

ALTER TABLE transfers
    DROP FOREIGN KEY fk_transfers_user,
    DROP FOREIGN KEY fk_transfers_source_account,
    DROP FOREIGN KEY fk_transfers_dest_account;

ALTER TABLE transactions
    DROP FOREIGN KEY fk_transactions_user,
    DROP FOREIGN KEY fk_transactions_account,
    DROP FOREIGN KEY fk_transactions_category,
    DROP FOREIGN KEY fk_transactions_type,
    DROP FOREIGN KEY fk_transactions_payment_method,
    DROP FOREIGN KEY fk_transactions_transfer,
    DROP FOREIGN KEY fk_transactions_original;

ALTER TABLE budgets
    DROP FOREIGN KEY fk_budgets_user,
    DROP FOREIGN KEY fk_budgets_category;

ALTER TABLE budget_alert_logs
    DROP FOREIGN KEY fk_budget_alerts_budget;

ALTER TABLE savings_goals
    DROP FOREIGN KEY fk_savings_goals_user,
    DROP FOREIGN KEY fk_savings_goals_account;

ALTER TABLE savings_contributions
    DROP FOREIGN KEY fk_savings_contrib_goal,
    DROP FOREIGN KEY fk_savings_contrib_account,
    DROP FOREIGN KEY fk_savings_contrib_tx;

ALTER TABLE recurring_transactions
    DROP FOREIGN KEY fk_recurring_user,
    DROP FOREIGN KEY fk_recurring_account,
    DROP FOREIGN KEY fk_recurring_category,
    DROP FOREIGN KEY fk_recurring_type,
    DROP FOREIGN KEY fk_recurring_payment_method;

ALTER TABLE recurring_executions
    DROP FOREIGN KEY fk_recurring_exec_recurring,
    DROP FOREIGN KEY fk_recurring_exec_tx;

ALTER TABLE notification_preferences
    DROP FOREIGN KEY fk_notif_prefs_user;

ALTER TABLE notifications
    DROP FOREIGN KEY fk_notifications_user;

ALTER TABLE audit_logs
    DROP FOREIGN KEY fk_audit_logs_user;

ALTER TABLE idempotency_keys
    DROP FOREIGN KEY fk_idempotency_user;

-- ----------------------------------------------------------------------------
-- FASE 2: Renombrar las 21 tablas al español (operación atómica sin pérdida)
-- ----------------------------------------------------------------------------
RENAME TABLE
    users                    TO usuarios,
    user_devices             TO dispositivos_usuario,
    refresh_tokens           TO tokens_actualizacion,
    password_reset_codes     TO codigos_recuperacion,
    accounts                 TO cuentas,
    categories               TO categorias,
    transaction_types        TO tipos_transaccion,
    payment_methods          TO metodos_pago,
    exchange_rates           TO tipos_cambio,
    transfers                TO transferencias,
    transactions             TO transacciones,
    budgets                  TO presupuestos,
    budget_alert_logs        TO alertas_presupuesto,
    savings_goals            TO objetivos_ahorro,
    savings_contributions    TO aportes_ahorro,
    recurring_transactions   TO transacciones_recurrentes,
    recurring_executions     TO ejecuciones_recurrentes,
    notification_preferences TO preferencias_notificacion,
    notifications            TO notificaciones,
    audit_logs               TO registros_auditoria,
    idempotency_keys         TO claves_idempotencia;

-- ----------------------------------------------------------------------------
-- FASE 3: Renombrar columnas, índices y restricciones CHECK en cada tabla
-- ----------------------------------------------------------------------------

-- 1. usuarios
ALTER TABLE usuarios
    DROP CHECK chk_users_theme,
    DROP CHECK chk_users_status,
    DROP CHECK chk_users_failed_attempts,
    DROP INDEX uk_users_email,
    DROP INDEX idx_users_status,
    RENAME COLUMN email TO correo_electronico,
    RENAME COLUMN password_hash TO hash_contrasena,
    RENAME COLUMN full_name TO nombre_completo,
    RENAME COLUMN phone TO telefono,
    RENAME COLUMN avatar_url TO url_avatar,
    RENAME COLUMN default_currency TO moneda_predeterminada,
    RENAME COLUMN timezone TO zona_horaria,
    RENAME COLUMN theme_preference TO preferencia_tema,
    RENAME COLUMN status TO estado,
    RENAME COLUMN failed_login_attempts TO intentos_fallidos_acceso,
    RENAME COLUMN locked_until TO bloqueado_hasta,
    RENAME COLUMN last_login_at TO ultimo_acceso_en,
    RENAME COLUMN created_at TO creado_en,
    RENAME COLUMN updated_at TO actualizado_en,
    ADD CONSTRAINT uk_usuarios_correo UNIQUE (correo_electronico),
    ADD CONSTRAINT chk_usuarios_tema CHECK (preferencia_tema IN ('DARK', 'LIGHT')),
    ADD CONSTRAINT chk_usuarios_estado CHECK (estado IN ('ACTIVE', 'LOCKED', 'DISABLED')),
    ADD CONSTRAINT chk_usuarios_intentos_fallidos CHECK (intentos_fallidos_acceso >= 0),
    ADD INDEX idx_usuarios_estado (estado);

-- 2. dispositivos_usuario
ALTER TABLE dispositivos_usuario
    DROP INDEX uk_user_devices_user_identifier,
    DROP INDEX idx_user_devices_user_last_seen,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN device_identifier TO identificador_dispositivo,
    RENAME COLUMN device_name TO nombre_dispositivo,
    RENAME COLUMN platform TO plataforma,
    RENAME COLUMN app_version TO version_app,
    RENAME COLUMN last_ip_address TO ultima_direccion_ip,
    RENAME COLUMN last_seen_at TO ultima_actividad_en,
    RENAME COLUMN trusted TO confiable,
    RENAME COLUMN revoked_at TO revocado_en,
    RENAME COLUMN created_at TO creado_en,
    RENAME COLUMN updated_at TO actualizado_en,
    ADD CONSTRAINT uk_dispositivos_usuario_identificador UNIQUE (usuario_id, identificador_dispositivo),
    ADD INDEX idx_dispositivos_usuario_actividad (usuario_id, ultima_actividad_en DESC);

-- 3. tokens_actualizacion
ALTER TABLE tokens_actualizacion
    DROP INDEX uk_refresh_tokens_hash,
    DROP INDEX idx_refresh_tokens_user_active,
    DROP INDEX idx_refresh_tokens_family,
    DROP INDEX fk_refresh_tokens_device,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN device_id TO dispositivo_id,
    RENAME COLUMN token_hash TO hash_token,
    RENAME COLUMN family_id TO familia_id,
    RENAME COLUMN expires_at TO expira_en,
    RENAME COLUMN revoked_at TO revocado_en,
    RENAME COLUMN revocation_reason TO motivo_revocacion,
    RENAME COLUMN replaced_by_hash TO reemplazado_por_hash,
    RENAME COLUMN created_at TO creado_en,
    ADD CONSTRAINT uk_tokens_actualizacion_hash UNIQUE (hash_token),
    ADD INDEX idx_tokens_actualizacion_usuario_activo (usuario_id, revocado_en, expira_en),
    ADD INDEX idx_tokens_actualizacion_familia (familia_id);

-- 4. codigos_recuperacion
ALTER TABLE codigos_recuperacion
    DROP CHECK chk_password_reset_attempts,
    DROP INDEX idx_password_reset_user_expires,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN code_hash TO hash_codigo,
    RENAME COLUMN expires_at TO expira_en,
    RENAME COLUMN attempts TO intentos,
    RENAME COLUMN used_at TO usado_en,
    RENAME COLUMN revoked_at TO revocado_en,
    RENAME COLUMN created_at TO creado_en,
    ADD CONSTRAINT chk_codigos_recuperacion_intentos CHECK (intentos >= 0),
    ADD INDEX idx_codigos_recuperacion_usuario_expira (usuario_id, expira_en DESC);

-- 5. cuentas
ALTER TABLE cuentas
    DROP CHECK chk_accounts_type,
    DROP CHECK chk_accounts_status,
    DROP CHECK chk_accounts_no_negative_when_disallowed,
    DROP CHECK chk_accounts_initial_no_negative,
    DROP INDEX uk_accounts_user_name,
    DROP INDEX idx_accounts_user_status,
    DROP INDEX idx_accounts_user_currency,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN name TO nombre,
    RENAME COLUMN account_type TO tipo_cuenta,
    RENAME COLUMN institution_name TO nombre_institucion,
    RENAME COLUMN currency TO moneda,
    RENAME COLUMN initial_balance TO saldo_inicial,
    RENAME COLUMN current_balance TO saldo_actual,
    RENAME COLUMN allow_negative TO permite_saldo_negativo,
    RENAME COLUMN icon_name TO nombre_icono,
    RENAME COLUMN status TO estado,
    RENAME COLUMN created_at TO creado_en,
    RENAME COLUMN updated_at TO actualizado_en,
    ADD CONSTRAINT uk_cuentas_usuario_nombre UNIQUE (usuario_id, nombre),
    ADD CONSTRAINT chk_cuentas_tipo CHECK (tipo_cuenta IN ('CASH', 'SAVINGS', 'CHECKING', 'BANK', 'DIGITAL_WALLET', 'OTHER')),
    ADD CONSTRAINT chk_cuentas_estado CHECK (estado IN ('ACTIVE', 'INACTIVE')),
    ADD CONSTRAINT chk_cuentas_sin_saldo_negativo CHECK (permite_saldo_negativo = 1 OR saldo_actual >= 0.0000),
    ADD CONSTRAINT chk_cuentas_saldo_inicial_no_negativo CHECK (permite_saldo_negativo = 1 OR saldo_inicial >= 0.0000),
    ADD INDEX idx_cuentas_usuario_estado (usuario_id, estado),
    ADD INDEX idx_cuentas_usuario_moneda (usuario_id, moneda);

-- 6. categorias (reconstruye columna generada alcance_propietario tras renombrar user_id)
ALTER TABLE categorias
    DROP CHECK chk_categories_flow_type,
    DROP CHECK chk_categories_system_scope,
    DROP INDEX uk_categories_scope_flow_name,
    DROP INDEX idx_categories_user_flow_active,
    DROP COLUMN owner_scope,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN name TO nombre,
    RENAME COLUMN flow_type TO tipo_flujo,
    RENAME COLUMN icon_name TO nombre_icono,
    RENAME COLUMN is_system TO es_sistema,
    RENAME COLUMN active TO activo,
    RENAME COLUMN created_at TO creado_en,
    RENAME COLUMN updated_at TO actualizado_en;

ALTER TABLE categorias
    ADD COLUMN alcance_propietario BIGINT GENERATED ALWAYS AS (COALESCE(usuario_id, 0)) STORED AFTER usuario_id,
    ADD CONSTRAINT uk_categorias_alcance_flujo_nombre UNIQUE (alcance_propietario, tipo_flujo, nombre),
    ADD CONSTRAINT chk_categorias_tipo_flujo CHECK (tipo_flujo IN ('INCOME', 'EXPENSE')),
    ADD CONSTRAINT chk_categorias_alcance_sistema CHECK ((es_sistema = 1 AND usuario_id IS NULL) OR (es_sistema = 0 AND usuario_id IS NOT NULL)),
    ADD INDEX idx_categorias_usuario_flujo_activo (usuario_id, tipo_flujo, activo);

-- 7. tipos_transaccion
ALTER TABLE tipos_transaccion
    DROP CHECK chk_transaction_types_sign,
    DROP INDEX uk_transaction_types_code,
    RENAME COLUMN code TO codigo,
    RENAME COLUMN name TO nombre,
    RENAME COLUMN balance_sign TO signo_saldo,
    RENAME COLUMN counts_in_income_expense TO cuenta_en_ingresos_gastos,
    RENAME COLUMN description TO descripcion,
    ADD CONSTRAINT uk_tipos_transaccion_codigo UNIQUE (codigo),
    ADD CONSTRAINT chk_tipos_transaccion_signo CHECK (signo_saldo IN (-1, 1));

-- 8. metodos_pago
ALTER TABLE metodos_pago
    DROP INDEX uk_payment_methods_code,
    RENAME COLUMN code TO codigo,
    RENAME COLUMN name TO nombre,
    RENAME COLUMN active TO activo,
    RENAME COLUMN created_at TO creado_en,
    ADD CONSTRAINT uk_metodos_pago_codigo UNIQUE (codigo);

-- 9. tipos_cambio
ALTER TABLE tipos_cambio
    DROP CHECK chk_exchange_rates_positive,
    DROP CHECK chk_exchange_rates_diff_currencies,
    DROP INDEX uk_exchange_rates_pair_time,
    DROP INDEX idx_exchange_rates_lookup,
    RENAME COLUMN base_currency TO moneda_origen,
    RENAME COLUMN target_currency TO moneda_destino,
    RENAME COLUMN rate TO tasa,
    RENAME COLUMN source TO fuente,
    RENAME COLUMN effective_at TO vigente_desde,
    RENAME COLUMN created_at TO creado_en,
    ADD CONSTRAINT chk_tipos_cambio_tasa_positiva CHECK (tasa > 0.00000000),
    ADD CONSTRAINT chk_tipos_cambio_monedas_distintas CHECK (moneda_origen <> moneda_destino),
    ADD CONSTRAINT uk_tipos_cambio_par_fecha UNIQUE (moneda_origen, moneda_destino, vigente_desde),
    ADD INDEX idx_tipos_cambio_consulta (moneda_origen, moneda_destino, vigente_desde DESC);

-- 10. transferencias
ALTER TABLE transferencias
    DROP CHECK chk_transfers_distinct_accounts,
    DROP CHECK chk_transfers_source_amount,
    DROP CHECK chk_transfers_dest_amount,
    DROP CHECK chk_transfers_exchange_rate,
    DROP CHECK chk_transfers_status,
    DROP INDEX uk_transfers_group_id,
    DROP INDEX idx_transfers_user_date,
    DROP INDEX idx_transfers_source_acc,
    DROP INDEX idx_transfers_dest_acc,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN source_account_id TO cuenta_origen_id,
    RENAME COLUMN destination_account_id TO cuenta_destino_id,
    RENAME COLUMN transfer_group_id TO grupo_transferencia_id,
    RENAME COLUMN source_amount TO monto_origen,
    RENAME COLUMN source_currency TO moneda_origen,
    RENAME COLUMN destination_amount TO monto_destino,
    RENAME COLUMN destination_currency TO moneda_destino,
    RENAME COLUMN exchange_rate TO tipo_cambio,
    RENAME COLUMN description TO descripcion,
    RENAME COLUMN transfer_date TO fecha_transferencia,
    RENAME COLUMN status TO estado,
    RENAME COLUMN voided_at TO anulado_en,
    RENAME COLUMN void_reason TO motivo_anulacion,
    RENAME COLUMN created_at TO creado_en,
    RENAME COLUMN updated_at TO actualizado_en,
    ADD CONSTRAINT uk_transferencias_grupo UNIQUE (grupo_transferencia_id),
    ADD CONSTRAINT chk_transferencias_cuentas_distintas CHECK (cuenta_origen_id <> cuenta_destino_id),
    ADD CONSTRAINT chk_transferencias_monto_origen CHECK (monto_origen > 0.0000),
    ADD CONSTRAINT chk_transferencias_monto_destino CHECK (monto_destino > 0.0000),
    ADD CONSTRAINT chk_transferencias_tipo_cambio CHECK (tipo_cambio > 0.00000000),
    ADD CONSTRAINT chk_transferencias_estado CHECK (estado IN ('CONFIRMED', 'VOIDED')),
    ADD INDEX idx_transferencias_usuario_fecha (usuario_id, fecha_transferencia DESC),
    ADD INDEX idx_transferencias_cuenta_origen (cuenta_origen_id, fecha_transferencia DESC),
    ADD INDEX idx_transferencias_cuenta_destino (cuenta_destino_id, fecha_transferencia DESC);

-- 11. transacciones
ALTER TABLE transacciones
    DROP CHECK chk_transactions_amount,
    DROP CHECK chk_transactions_rate,
    DROP CHECK chk_transactions_base_amount,
    DROP CHECK chk_transactions_status,
    DROP INDEX uk_transactions_reference,
    DROP INDEX idx_transactions_user_date_status,
    DROP INDEX idx_transactions_user_account_date,
    DROP INDEX idx_transactions_user_category_date,
    DROP INDEX idx_transactions_user_type_date,
    DROP INDEX idx_transactions_transfer,
    DROP INDEX idx_transactions_original,
    DROP INDEX fk_transactions_account,
    DROP INDEX fk_transactions_category,
    DROP INDEX fk_transactions_type,
    DROP INDEX fk_transactions_payment_method,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN account_id TO cuenta_id,
    RENAME COLUMN category_id TO categoria_id,
    RENAME COLUMN transaction_type_id TO tipo_transaccion_id,
    RENAME COLUMN payment_method_id TO metodo_pago_id,
    RENAME COLUMN transfer_id TO transferencia_id,
    RENAME COLUMN original_transaction_id TO transaccion_original_id,
    RENAME COLUMN reference_code TO codigo_referencia,
    RENAME COLUMN amount TO monto,
    RENAME COLUMN currency TO moneda,
    RENAME COLUMN exchange_rate_to_base TO tipo_cambio_a_base,
    RENAME COLUMN base_amount TO monto_base,
    RENAME COLUMN description TO descripcion,
    RENAME COLUMN source_or_merchant TO origen_o_comercio,
    RENAME COLUMN notes TO notas,
    RENAME COLUMN receipt_url TO url_comprobante,
    RENAME COLUMN receipt_mime_type TO tipo_mime_comprobante,
    RENAME COLUMN transaction_date TO fecha_transaccion,
    RENAME COLUMN status TO estado,
    RENAME COLUMN voided_at TO anulado_en,
    RENAME COLUMN void_reason TO motivo_anulacion,
    RENAME COLUMN created_by TO creado_por,
    RENAME COLUMN updated_by TO actualizado_por,
    RENAME COLUMN created_at TO creado_en,
    RENAME COLUMN updated_at TO actualizado_en,
    ADD CONSTRAINT uk_transacciones_referencia UNIQUE (codigo_referencia),
    ADD CONSTRAINT chk_transacciones_monto CHECK (monto > 0.0000),
    ADD CONSTRAINT chk_transacciones_tipo_cambio CHECK (tipo_cambio_a_base > 0.00000000),
    ADD CONSTRAINT chk_transacciones_monto_base CHECK (monto_base > 0.0000),
    ADD CONSTRAINT chk_transacciones_estado CHECK (estado IN ('CONFIRMED', 'VOIDED')),
    ADD INDEX idx_transacciones_usuario_fecha_estado (usuario_id, fecha_transaccion DESC, estado),
    ADD INDEX idx_transacciones_usuario_cuenta_fecha (usuario_id, cuenta_id, fecha_transaccion DESC),
    ADD INDEX idx_transacciones_usuario_categoria_fecha (usuario_id, categoria_id, fecha_transaccion DESC),
    ADD INDEX idx_transacciones_usuario_tipo_fecha (usuario_id, tipo_transaccion_id, fecha_transaccion DESC),
    ADD INDEX idx_transacciones_transferencia (transferencia_id),
    ADD INDEX idx_transacciones_original (transaccion_original_id);

-- 12. presupuestos
ALTER TABLE presupuestos
    DROP CHECK chk_budgets_period_type,
    DROP CHECK chk_budgets_amount,
    DROP CHECK chk_budgets_dates,
    DROP CHECK chk_budgets_status,
    DROP INDEX idx_budgets_user_status_dates,
    DROP INDEX idx_budgets_user_category,
    DROP INDEX fk_budgets_category,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN category_id TO categoria_id,
    RENAME COLUMN name TO nombre,
    RENAME COLUMN period_type TO tipo_periodo,
    RENAME COLUMN budgeted_amount TO monto_presupuestado,
    RENAME COLUMN currency TO moneda,
    RENAME COLUMN start_date TO fecha_inicio,
    RENAME COLUMN end_date TO fecha_fin,
    RENAME COLUMN status TO estado,
    RENAME COLUMN created_at TO creado_en,
    RENAME COLUMN updated_at TO actualizado_en,
    ADD CONSTRAINT chk_presupuestos_tipo_periodo CHECK (tipo_periodo IN ('WEEKLY', 'MONTHLY', 'CUSTOM')),
    ADD CONSTRAINT chk_presupuestos_monto CHECK (monto_presupuestado > 0.0000),
    ADD CONSTRAINT chk_presupuestos_fechas CHECK (fecha_fin >= fecha_inicio),
    ADD CONSTRAINT chk_presupuestos_estado CHECK (estado IN ('ACTIVE', 'CLOSED', 'ARCHIVED')),
    ADD INDEX idx_presupuestos_usuario_estado_fechas (usuario_id, estado, fecha_inicio, fecha_fin),
    ADD INDEX idx_presupuestos_usuario_categoria (usuario_id, categoria_id);

-- 13. alertas_presupuesto
ALTER TABLE alertas_presupuesto
    DROP CHECK chk_budget_alert_threshold,
    DROP INDEX uk_budget_alerts_budget_threshold,
    RENAME COLUMN budget_id TO presupuesto_id,
    RENAME COLUMN threshold_percent TO porcentaje_umbral,
    RENAME COLUMN triggered_at TO disparado_en,
    ADD CONSTRAINT uk_alertas_presupuesto_umbral UNIQUE (presupuesto_id, porcentaje_umbral),
    ADD CONSTRAINT chk_alertas_presupuesto_umbral CHECK (porcentaje_umbral IN (50, 80, 100, 101));

-- 14. objetivos_ahorro
ALTER TABLE objetivos_ahorro
    DROP CHECK chk_savings_goals_target,
    DROP CHECK chk_savings_goals_current,
    DROP CHECK chk_savings_goals_status,
    DROP INDEX idx_savings_goals_user_status,
    DROP INDEX fk_savings_goals_account,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN linked_account_id TO cuenta_vinculada_id,
    RENAME COLUMN name TO nombre,
    RENAME COLUMN target_amount TO monto_objetivo,
    RENAME COLUMN current_amount TO monto_actual,
    RENAME COLUMN currency TO moneda,
    RENAME COLUMN target_date TO fecha_objetivo,
    RENAME COLUMN icon_name TO nombre_icono,
    RENAME COLUMN status TO estado,
    RENAME COLUMN completed_at TO completado_en,
    RENAME COLUMN created_at TO creado_en,
    RENAME COLUMN updated_at TO actualizado_en,
    ADD CONSTRAINT chk_objetivos_ahorro_monto_objetivo CHECK (monto_objetivo > 0.0000),
    ADD CONSTRAINT chk_objetivos_ahorro_monto_actual CHECK (monto_actual >= 0.0000),
    ADD CONSTRAINT chk_objetivos_ahorro_estado CHECK (estado IN ('ACTIVE', 'COMPLETED', 'CANCELLED')),
    ADD INDEX idx_objetivos_ahorro_usuario_estado (usuario_id, estado);

-- 15. aportes_ahorro
ALTER TABLE aportes_ahorro
    DROP CHECK chk_savings_contrib_kind,
    DROP CHECK chk_savings_contrib_amount,
    DROP INDEX uk_savings_contrib_tx,
    DROP INDEX idx_savings_contrib_goal_date,
    DROP INDEX fk_savings_contrib_account,
    RENAME COLUMN savings_goal_id TO objetivo_ahorro_id,
    RENAME COLUMN account_id TO cuenta_id,
    RENAME COLUMN transaction_id TO transaccion_id,
    RENAME COLUMN movement_kind TO tipo_movimiento,
    RENAME COLUMN amount TO monto,
    RENAME COLUMN notes TO notas,
    RENAME COLUMN contributed_at TO aportado_en,
    ADD CONSTRAINT uk_aportes_ahorro_transaccion UNIQUE (transaccion_id),
    ADD CONSTRAINT chk_aportes_ahorro_tipo CHECK (tipo_movimiento IN ('CONTRIBUTION', 'WITHDRAWAL')),
    ADD CONSTRAINT chk_aportes_ahorro_monto CHECK (monto > 0.0000),
    ADD INDEX idx_aportes_ahorro_objetivo_fecha (objetivo_ahorro_id, aportado_en DESC);

-- 16. transacciones_recurrentes
ALTER TABLE transacciones_recurrentes
    DROP CHECK chk_recurring_amount,
    DROP CHECK chk_recurring_frequency,
    DROP CHECK chk_recurring_interval,
    DROP CHECK chk_recurring_dates,
    DROP INDEX idx_recurring_active_next_date,
    DROP INDEX idx_recurring_user_active,
    DROP INDEX fk_recurring_account,
    DROP INDEX fk_recurring_category,
    DROP INDEX fk_recurring_type,
    DROP INDEX fk_recurring_payment_method,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN account_id TO cuenta_id,
    RENAME COLUMN category_id TO categoria_id,
    RENAME COLUMN transaction_type_id TO tipo_transaccion_id,
    RENAME COLUMN payment_method_id TO metodo_pago_id,
    RENAME COLUMN title TO titulo,
    RENAME COLUMN description TO descripcion,
    RENAME COLUMN amount TO monto,
    RENAME COLUMN currency TO moneda,
    RENAME COLUMN frequency TO frecuencia,
    RENAME COLUMN interval_value TO valor_intervalo,
    RENAME COLUMN start_date TO fecha_inicio,
    RENAME COLUMN end_date TO fecha_fin,
    RENAME COLUMN next_execution_date TO proxima_fecha_ejecucion,
    RENAME COLUMN active TO activo,
    RENAME COLUMN created_at TO creado_en,
    RENAME COLUMN updated_at TO actualizado_en,
    ADD CONSTRAINT chk_recurrentes_monto CHECK (monto > 0.0000),
    ADD CONSTRAINT chk_recurrentes_frecuencia CHECK (frecuencia IN ('DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY')),
    ADD CONSTRAINT chk_recurrentes_intervalo CHECK (valor_intervalo >= 1),
    ADD CONSTRAINT chk_recurrentes_fechas CHECK (fecha_fin IS NULL OR fecha_fin >= fecha_inicio),
    ADD INDEX idx_recurrentes_activo_proxima_fecha (activo, proxima_fecha_ejecucion),
    ADD INDEX idx_recurrentes_usuario_activo (usuario_id, activo);

-- 17. ejecuciones_recurrentes
ALTER TABLE ejecuciones_recurrentes
    DROP CHECK chk_recurring_exec_status,
    DROP INDEX uk_recurring_exec_unique_slot,
    DROP INDEX fk_recurring_exec_tx,
    RENAME COLUMN recurring_transaction_id TO transaccion_recurrente_id,
    RENAME COLUMN transaction_id TO transaccion_id,
    RENAME COLUMN scheduled_date TO fecha_programada,
    RENAME COLUMN execution_status TO estado_ejecucion,
    RENAME COLUMN error_message TO mensaje_error,
    RENAME COLUMN executed_at TO ejecutado_en,
    ADD CONSTRAINT uk_ejecuciones_recurrentes_turno UNIQUE (transaccion_recurrente_id, fecha_programada),
    ADD CONSTRAINT chk_ejecuciones_recurrentes_estado CHECK (estado_ejecucion IN ('SUCCESS', 'FAILED', 'SKIPPED'));

-- 18. preferencias_notificacion
ALTER TABLE preferencias_notificacion
    DROP CHECK chk_notif_reminder_days,
    DROP INDEX uk_notif_prefs_user,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN budget_alerts_enabled TO alertas_presupuesto_activas,
    RENAME COLUMN savings_alerts_enabled TO alertas_ahorro_activas,
    RENAME COLUMN recurring_reminders_enabled TO recordatorios_recurrentes_activos,
    RENAME COLUMN weekly_summary_enabled TO resumen_semanal_activo,
    RENAME COLUMN monthly_summary_enabled TO resumen_mensual_activo,
    RENAME COLUMN email_notifications_enabled TO notificaciones_correo_activas,
    RENAME COLUMN push_notifications_enabled TO notificaciones_push_activas,
    RENAME COLUMN recurring_reminder_days_before TO dias_aviso_recurrente,
    RENAME COLUMN updated_at TO actualizado_en,
    ADD CONSTRAINT uk_preferencias_notificacion_usuario UNIQUE (usuario_id),
    ADD CONSTRAINT chk_preferencias_notificacion_dias CHECK (dias_aviso_recurrente BETWEEN 0 AND 30);

-- 19. notificaciones
ALTER TABLE notificaciones
    DROP CHECK chk_notif_type,
    DROP INDEX idx_notifications_user_read_created,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN notification_type TO tipo_notificacion,
    RENAME COLUMN title TO titulo,
    RENAME COLUMN body TO cuerpo,
    RENAME COLUMN reference_entity TO entidad_referencia,
    RENAME COLUMN reference_id TO referencia_id,
    RENAME COLUMN is_read TO leida,
    RENAME COLUMN read_at TO leida_en,
    RENAME COLUMN created_at TO creado_en,
    ADD CONSTRAINT chk_notificaciones_tipo CHECK (tipo_notificacion IN (
        'BUDGET_50', 'BUDGET_80', 'BUDGET_100', 'BUDGET_EXCEEDED',
        'SAVINGS_MILESTONE', 'SAVINGS_COMPLETED',
        'RECURRING_UPCOMING', 'RECURRING_EXECUTED', 'RECURRING_FAILED',
        'FINANCIAL_SUMMARY', 'SECURITY_ALERT', 'SYSTEM'
    )),
    ADD INDEX idx_notificaciones_usuario_leida_creado (usuario_id, leida, creado_en DESC);

-- 20. registros_auditoria
ALTER TABLE registros_auditoria
    DROP INDEX idx_audit_logs_user_created,
    DROP INDEX idx_audit_logs_entity,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN entity_name TO nombre_entidad,
    RENAME COLUMN entity_id TO entidad_id,
    RENAME COLUMN action TO accion,
    RENAME COLUMN old_values TO valores_anteriores,
    RENAME COLUMN new_values TO valores_nuevos,
    RENAME COLUMN ip_address TO direccion_ip,
    RENAME COLUMN user_agent TO agente_usuario,
    RENAME COLUMN created_at TO creado_en,
    ADD INDEX idx_registros_auditoria_usuario_creado (usuario_id, creado_en DESC),
    ADD INDEX idx_registros_auditoria_entidad (nombre_entidad, entidad_id);

-- 21. claves_idempotencia
ALTER TABLE claves_idempotencia
    DROP INDEX uk_idempotency_user_key,
    DROP INDEX idx_idempotency_expires,
    RENAME COLUMN user_id TO usuario_id,
    RENAME COLUMN idempotency_key TO clave_idempotencia,
    RENAME COLUMN endpoint TO ruta_endpoint,
    RENAME COLUMN request_hash TO hash_solicitud,
    RENAME COLUMN response_status TO estado_respuesta,
    RENAME COLUMN response_body TO cuerpo_respuesta,
    RENAME COLUMN created_at TO creado_en,
    RENAME COLUMN expires_at TO expira_en,
    ADD CONSTRAINT uk_claves_idempotencia_usuario_clave UNIQUE (usuario_id, clave_idempotencia),
    ADD INDEX idx_claves_idempotencia_expira (expira_en);

-- ----------------------------------------------------------------------------
-- FASE 4: Recrear todas las llaves foráneas en español con las mismas reglas
-- ----------------------------------------------------------------------------
ALTER TABLE dispositivos_usuario
    ADD CONSTRAINT fk_dispositivos_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE;

ALTER TABLE tokens_actualizacion
    ADD CONSTRAINT fk_tokens_actualizacion_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_tokens_actualizacion_dispositivo
        FOREIGN KEY (dispositivo_id) REFERENCES dispositivos_usuario (id) ON DELETE SET NULL;

ALTER TABLE codigos_recuperacion
    ADD CONSTRAINT fk_codigos_recuperacion_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE;

ALTER TABLE cuentas
    ADD CONSTRAINT fk_cuentas_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE RESTRICT;

ALTER TABLE categorias
    ADD CONSTRAINT fk_categorias_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE RESTRICT;

ALTER TABLE transferencias
    ADD CONSTRAINT fk_transferencias_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_transferencias_cuenta_origen
        FOREIGN KEY (cuenta_origen_id) REFERENCES cuentas (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_transferencias_cuenta_destino
        FOREIGN KEY (cuenta_destino_id) REFERENCES cuentas (id) ON DELETE RESTRICT;

ALTER TABLE transacciones
    ADD CONSTRAINT fk_transacciones_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_transacciones_cuenta
        FOREIGN KEY (cuenta_id) REFERENCES cuentas (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_transacciones_categoria
        FOREIGN KEY (categoria_id) REFERENCES categorias (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_transacciones_tipo
        FOREIGN KEY (tipo_transaccion_id) REFERENCES tipos_transaccion (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_transacciones_metodo_pago
        FOREIGN KEY (metodo_pago_id) REFERENCES metodos_pago (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_transacciones_transferencia
        FOREIGN KEY (transferencia_id) REFERENCES transferencias (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_transacciones_original
        FOREIGN KEY (transaccion_original_id) REFERENCES transacciones (id) ON DELETE RESTRICT;

ALTER TABLE presupuestos
    ADD CONSTRAINT fk_presupuestos_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_presupuestos_categoria
        FOREIGN KEY (categoria_id) REFERENCES categorias (id) ON DELETE RESTRICT;

ALTER TABLE alertas_presupuesto
    ADD CONSTRAINT fk_alertas_presupuesto_presupuesto
        FOREIGN KEY (presupuesto_id) REFERENCES presupuestos (id) ON DELETE CASCADE;

ALTER TABLE objetivos_ahorro
    ADD CONSTRAINT fk_objetivos_ahorro_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_objetivos_ahorro_cuenta
        FOREIGN KEY (cuenta_vinculada_id) REFERENCES cuentas (id) ON DELETE RESTRICT;

ALTER TABLE aportes_ahorro
    ADD CONSTRAINT fk_aportes_ahorro_objetivo
        FOREIGN KEY (objetivo_ahorro_id) REFERENCES objetivos_ahorro (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_aportes_ahorro_cuenta
        FOREIGN KEY (cuenta_id) REFERENCES cuentas (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_aportes_ahorro_transaccion
        FOREIGN KEY (transaccion_id) REFERENCES transacciones (id) ON DELETE RESTRICT;

ALTER TABLE transacciones_recurrentes
    ADD CONSTRAINT fk_recurrentes_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_recurrentes_cuenta
        FOREIGN KEY (cuenta_id) REFERENCES cuentas (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_recurrentes_categoria
        FOREIGN KEY (categoria_id) REFERENCES categorias (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_recurrentes_tipo
        FOREIGN KEY (tipo_transaccion_id) REFERENCES tipos_transaccion (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_recurrentes_metodo_pago
        FOREIGN KEY (metodo_pago_id) REFERENCES metodos_pago (id) ON DELETE RESTRICT;

ALTER TABLE ejecuciones_recurrentes
    ADD CONSTRAINT fk_ejecuciones_recurrentes_programacion
        FOREIGN KEY (transaccion_recurrente_id) REFERENCES transacciones_recurrentes (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_ejecuciones_recurrentes_transaccion
        FOREIGN KEY (transaccion_id) REFERENCES transacciones (id) ON DELETE RESTRICT;

ALTER TABLE preferencias_notificacion
    ADD CONSTRAINT fk_preferencias_notificacion_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE;

ALTER TABLE notificaciones
    ADD CONSTRAINT fk_notificaciones_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE;

ALTER TABLE registros_auditoria
    ADD CONSTRAINT fk_registros_auditoria_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE SET NULL;

ALTER TABLE claves_idempotencia
    ADD CONSTRAINT fk_claves_idempotencia_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE;
