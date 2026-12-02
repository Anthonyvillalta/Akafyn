# Modelo de Base de Datos MySQL 8 — FINANZA

## 1. Visión General

El modelo relacional de **FINANZA** está normalizado en Tercera Forma Normal (3FN) y gestionado exclusivamente mediante migraciones versionadas **Flyway** (`backend/src/main/resources/db/migration/`).

- **Motor:** MySQL 8.0 (`InnoDB`)
- **Codificación:** `utf8mb4` / `utf8mb4_unicode_ci`
- **Zona horaria de almacenamiento:** `UTC` (`DATETIME(6)`)
- **Precisión monetaria:** `DECIMAL(19, 4)` para importes y saldos; `DECIMAL(19, 8)` para tipos de cambio (`tipos_cambio`).
- **Trazabilidad financiera:** Prohibida la eliminación física de transacciones y transferencias confirmadas (`ON DELETE RESTRICT`). Se utiliza estado `VOIDED` + asientos compensatorios (`REVERSAL_CREDIT` / `REVERSAL_DEBIT`) + `registros_auditoria`.

## 2. Migraciones Flyway

| Versión | Archivo | Contenido |
| :--- | :--- | :--- |
| `V1` | `V1__create_auth_and_users_tables.sql` | Esquema inicial de autenticación y usuarios |
| `V2` | `V2__create_accounts_categories_and_catalogs.sql` | Esquema inicial de cuentas, categorías y catálogos |
| `V3` | `V3__create_transactions_and_transfers.sql` | Esquema inicial de transferencias y transacciones |
| `V4` | `V4__create_budgets_and_savings.sql` | Esquema inicial de presupuestos y objetivos de ahorro |
| `V5` | `V5__create_recurring_notifications_and_audit.sql` | Esquema inicial de recurrencias, notificaciones, auditoría e idempotencia |
| `V6` | `V6__seed_initial_catalogs_and_exchange_rates.sql` | Tipos de operación, métodos de pago, categorías iniciales PEN (ingresos y gastos) y tasas referenciales |
| `V7` | `V7__traducir_esquema_a_espanol.sql` | Renombrado incremental de las 21 tablas, columnas, índices, llaves foráneas y checks al español conservando el 100% de los datos |

### Tablas actuales en MySQL (21)
- **Autenticación y usuarios:** `usuarios`, `dispositivos_usuario`, `tokens_actualizacion`, `codigos_recuperacion`
- **Cuentas y catálogos:** `cuentas`, `categorias`, `tipos_transaccion`, `metodos_pago`, `tipos_cambio`
- **Movimientos:** `transferencias`, `transacciones`
- **Planificación y ahorro:** `presupuestos`, `alertas_presupuesto`, `objetivos_ahorro`, `aportes_ahorro`
- **Automatización y control:** `transacciones_recurrentes`, `ejecuciones_recurrentes`, `preferencias_notificacion`, `notificaciones`, `registros_auditoria`, `claves_idempotencia`

## 3. Ejecución con Docker Compose

```bash
cd docker
docker compose up -d mysql
```

Variables configurables (con valores por defecto para desarrollo):
- `MYSQL_DATABASE=finanza_db`
- `MYSQL_USER=finanza_app`
- `MYSQL_PASSWORD=FinanzaApp2026!`
- `MYSQL_PORT=3306`

## 4. Verificación de Integridad

El script `docs/database/verify_schema_integrity.sql` valida:
1. Existencia de las 21 tablas bajo motor `InnoDB` y colación `utf8mb4_unicode_ci`.
2. Ausencia total de tipos de punto flotante (`FLOAT`, `DOUBLE`).
3. Presencia de `DECIMAL(19,4)` / `DECIMAL(19,8)`, llaves foráneas `ON DELETE RESTRICT` y restricciones `CHECK`.
4. Poblado correcto de catálogos iniciales en `V6`.
