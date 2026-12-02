# Seguridad, Reglas Contables y Verificación QA — FINANZA

## 1. Controles de Seguridad Implementados

### Backend
1. **Identidad derivada exclusivamente del contexto Spring Security**: Ningún servicio confía en un `userId` enviado en DTOs o query params; toda consulta y mutación utiliza `SecurityUtils.currentUserId()`.
2. **Aislamiento multi-tenant (anti-IDOR)**: Cuentas, categorías personalizadas, movimientos, comprobantes, transferencias, presupuestos, metas de ahorro, recurrentes, notificaciones y logs de auditoría filtran por `userId` del token JWT.
3. **Autenticación y Ciclo de Vida de Tokens**:
   * Contraseñas cifradas con `BCryptPasswordEncoder(12)` y bloqueo temporal tras 5 fallos consecutivos (`ACCOUNT_LOCKED`).
   * *Access Token* JWT `HS256` de vida corta (`15 min` por defecto) y *Refresh Token* opaco con hash `SHA-256` en BD, rotación por familia (`family_id`) y revocación completa ante detección de reuso.
   * Recuperación por OTP de 6 dígitos con hash en BD, caducidad de 15 minutos y máximo 5 intentos.
4. **Rate Limiting y Hardening HTTP**: Bucket4j protege `/api/v1/auth/**`; `GlobalExceptionHandler` y `FinanzaSecurityHandlers` omiten trazas y mensajes SQL internos; Swagger UI deshabilitado por defecto en perfil `prod`.

### Android
1. **Cifrado de sesión**: Access Token y Refresh Token almacenados en DataStore cifrado con **Google Tink (`AES-256-GCM`)** y clave maestra en **Android Keystore**.
2. **Rotación sincronizada y limpieza de caché**: `TokenAuthenticator` usa `Mutex` para refrescar una sola vez ante ráfagas de respuestas `401`. Si el refresh token es revocado/expirado en servidor, limpia sesión cifrada y purga `FinanzaDatabase` (`Room`). Ante caída momentánea de red no borra credenciales locales.
3. **Aislamiento en dispositivo compartido**: Al iniciar sesión con un usuario distinto, `AuthRepositoryImpl` purga `FinanzaDatabase`.
4. **Higiene de logs y R8**: `HttpLoggingInterceptor` redacta cabeceras `Authorization` y `Cookie` y pasa a `Level.NONE` en Release; ProGuard/R8 remueve llamadas `Log.v/d/i`.

---

## 2. Garantías Contables (ACID MySQL 8)

* Todas las mutaciones de saldo usan `@Transactional(isolation = Isolation.READ_COMMITTED)` y bloqueo pesimista ordenado por `account.id` ascendente para evitar *deadlocks* en transferencias.
* Prohibido `DELETE` físico de operaciones confirmadas: toda anulación (`VOIDED`) crea su asiento compensatorio (`REVERSAL_CREDIT` / `REVERSAL_DEBIT`) e inserta evento en `audit_logs`.
* Transferencias y aportes de ahorro tienen `counts_in_income_expense = false`, por lo que nunca distorsionan ingresos/gastos mensuales; el **Patrimonio Neto** suma saldos disponibles + saldo reservado en objetivos sin doble conteo.
* Alerta de presupuestos (`50%`, `80%`, `100%`, `EXCEEDED`) protegida con `UNIQUE(budget_id, threshold_percent)` y ejecución recurrente protegida con `UNIQUE(recurring_transaction_id, scheduled_date)`.

---

## 3. Comandos de Verificación de Pruebas

### Backend (Unitarias, Controladores, Seguridad e Integración MySQL 8)
```bash
cd backend
# Con variable FINANZA_MYSQL_TEST_URL apuntando a MySQL 8.0 se ejecuta también la suite E2E contra BD real:
./gradlew test
```

### Android (Unitarias JVM + Compilación UI Tests + APKs)
```bash
cd android
./gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest
```
Para ejecutar las pruebas instrumentadas Compose UI (`FinanzaUiSmokeTests`) con un dispositivo o emulador conectado:
```bash
./gradlew connectedDebugAndroidTest
```
