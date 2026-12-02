# Guía de Integración API REST (`/api/v1/`) — FINANZA

Todas las rutas privadas requieren el encabezado HTTP:
```http
Authorization: Bearer <access_token_jwt>
X-Device-Id: <uuid_dispositivo>
Accept: application/json
```

---

## 1. Sobre Estándar de Respuesta (`ApiResponse<T>`)

Todas las respuestas de éxito y error siguen la misma estructura:
```json
{
  "success": true,
  "message": "Movimiento registrado correctamente",
  "data": { ... },
  "error": null,
  "timestamp": "2026-11-18T05:00:00Z",
  "traceId": "9a1f3c2d8e4b1077"
}
```
Los importes monetarios se serializan en texto decimal exacto (`"1500.0000"`) para evitar pérdida de precisión en clientes móviles.

---

## 2. Códigos de Estado y Errores Semánticos

| HTTP | Código `error.code` | Significado |
| :---: | :--- | :--- |
| `400` | `VALIDATION_ERROR`, `MALFORMED_REQUEST` | Campos inválidos (`error.fieldErrors` detalla cada campo) o JSON malformado. |
| `401` | `UNAUTHORIZED`, `INVALID_CREDENTIALS`, `REFRESH_TOKEN_REVOKED` | Token ausente, expirado o revocado. Android dispara rotación automática vía `/auth/refresh`. |
| `403` | `FORBIDDEN_RESOURCE` | Acceso denegado sobre recurso protegido. |
| `404` | `RESOURCE_NOT_FOUND` | Recurso inexistente o perteneciente a otro usuario (aislamiento anti-IDOR). |
| `409` | `DUPLICATE_RESOURCE`, `IDEMPOTENCY_CONFLICT`, `BUSINESS_RULE_VIOLATION` | Nombre duplicado o reuso de `Idempotency-Key` con payload distinto. |
| `422` | `INSUFFICIENT_BALANCE`, `BUSINESS_RULE_VIOLATION` | Incumplimiento de regla financiera (saldo insuficiente, autotransferencia, archivo MIME prohibido). |
| `423` | `ACCOUNT_LOCKED` | Cuenta bloqueada temporalmente tras 5 intentos fallidos de inicio de sesión. |
| `429` | `RATE_LIMIT_EXCEEDED` | Límite Bucket4j excedido en endpoints `/api/v1/auth/**`. |

---

## 3. Idempotencia en Operaciones Monetarias (`Idempotency-Key`)

Los endpoints críticos soportan el encabezado `Idempotency-Key: <UUID>`:
* `POST /api/v1/accounts`
* `POST /api/v1/transactions`
* `POST /api/v1/transactions/{id}/void`
* `POST /api/v1/transfers`
* `POST /api/v1/transfers/{id}/void`
* `POST /api/v1/savings-goals/{id}/contributions`
* `POST /api/v1/savings-goals/{id}/withdrawals`

**Comportamiento:**
1. Si llega una petición con la misma `(user_id, idempotency_key)` y **mismo payload**, el backend devuelve la respuesta almacenada sin volver a descontar saldo.
2. Si llega con la misma clave pero **payload diferente**, responde `409 IDEMPOTENCY_CONFLICT`.

---

## 4. Resumen de Módulos REST

* **Auth & Sesiones:** `/api/v1/auth/{register,login,refresh,logout,logout-all,forgot-password,verify-reset-code,reset-password,sessions}`
* **Perfil & Auditoría:** `/api/v1/users/me`, `/api/v1/users/me/password`, `/api/v1/audit-logs`
* **Catálogos & Monedas:** `/api/v1/catalogs/{payment-methods,transaction-types}`, `/api/v1/currencies/exchange-rates`
* **Cuentas & Categorías:** `/api/v1/accounts`, `/api/v1/categories`
* **Movimientos & Comprobantes:** `/api/v1/transactions`, `/api/v1/transactions/{id}/void`, `/api/v1/transactions/{id}/receipt`
* **Transferencias:** `/api/v1/transfers`, `/api/v1/transfers/{id}/void`
* **Presupuestos & Ahorro:** `/api/v1/budgets`, `/api/v1/savings-goals`
* **Recurrentes:** `/api/v1/recurring-transactions`
* **Dashboard, Estadísticas y Exportación:** `/api/v1/reports/{dashboard,income-expenses,categories,cash-flow,export/pdf,export/excel}`
* **Notificaciones:** `/api/v1/notifications`, `/api/v1/notifications/preferences`
