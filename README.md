# FINANZA — Plataforma Full Stack de Finanzas Personales

**FINANZA** es una aplicación empresarial completa para gestión de finanzas personales orientada inicialmente al mercado peruano (**PEN — S/**) con soporte multi-moneda (`USD`, `EUR`, tasas configurables), arquitectura desacoplada **3 capas**, persistencia relacional ACID en **MySQL 8**, backend **Spring Boot 3.4 + Kotlin** y cliente nativo **Android (Jetpack Compose + Material 3)**.

---

## Arquitectura y Stack Tecnológico

| Capa | Tecnologías |
| :--- | :--- |
| **Android Nativo (`android/`)** | Kotlin 2.1.0, Jetpack Compose (BOM `2024.12.01`), Material Design 3 (Dark-First `#0A0B0E` + `#FF6B00` y Light Mode), Clean Architecture + MVVM, Navigation Compose, Hilt (`2.53.1`), Retrofit `2.11.0`, Kotlinx Serialization, OkHttp `TokenAuthenticator`, Room `2.6.1`, DataStore + Google Tink (`AES-256-GCM` respaldado por **Android Keystore**), gráficos nativos Canvas (`Line`, `Bar`, `Donut`). |
| **Backend (`backend/`)** | Kotlin 2.1.0, Java 17 LTS, Spring Boot `3.4.2`, Spring Security (Stateless JWT `HS256`, BCrypt factor 12), JJWT `0.12.6`, Bucket4j (Rate Limiting), Spring Data JPA / Hibernate, Flyway (`V1`–`V6`), Spring Mail (OTP HTML), OpenPDF `1.3.38`, Apache POI `5.2.3`, Springdoc OpenAPI / Swagger UI `2.7.0`. |
| **Base de Datos (`docker/`, `docs/database/`)** | MySQL `8.0` (`InnoDB`, `utf8mb4_unicode_ci`), 21 tablas normalizadas en 3FN, `DECIMAL(19,4)` y `DECIMAL(19,8)` sin tipos flotantes, `CHECK` y `ON DELETE RESTRICT`, auditoría e idempotencia. |

---

## Estructura del Repositorio

```text
APP-FINANZAS/
├── android/                  # Proyecto Android Gradle Kotlin DSL (Clean Architecture + MVVM)
│   ├── app/                  # Aplicación principal, Design System, pruebas unitarias y UI Compose
│   ├── gradle/               # libs.versions.toml centralizado
│   ├── keystore.properties.example
│   └── local.properties.example
├── backend/                  # API REST Spring Boot 3.4.2 + Kotlin (/api/v1/)
│   ├── src/main/kotlin/      # Módulos auth, user, account, category, transaction, transfer, budget, savings, recurring, notification, report
│   ├── src/main/resources/   # application*.yml, plantillas correo y migraciones Flyway V1–V6
│   ├── src/test/kotlin/      # Suites unitarias, seguridad, controladores e integración MySQL 8
│   └── Dockerfile            # Build multi-stage sin usuario root
├── docker/
│   ├── docker-compose.yml    # Stack completo: MySQL 8 + Backend API (+ Mailpit perfil dev)
│   ├── mysql/init.sql
│   └── .env.example
└── docs/
    ├── api/API_GUIDE.md
    ├── database/README.md
    ├── database/verify_schema_integrity.sql
    ├── deployment/SETUP_AND_DEPLOYMENT.md
    └── qa/SECURITY_AND_VERIFICATION.md
```

---

## Inicio Rápido

### 1. Levantar Backend + MySQL 8 con Docker Compose
```bash
cd docker
cp .env.example .env
# Opcional perfil dev con servidor SMTP local Mailpit en http://localhost:8025:
docker compose --profile dev up -d --build
```
Verificar salud de la API:
```bash
curl http://localhost:8080/api/v1/health
```
Documentación Swagger UI (habilitada en `local`/`dev`):
- `http://localhost:8080/swagger-ui.html`

### 2. Compilar e Instalar Aplicación Android
1. Copia `android/local.properties.example` a `android/local.properties` y configura `sdk.dir`.
2. Para **Emulador Android Studio**, el valor predeterminado ya apunta a `http://10.0.2.2:8080/api/v1/`.
3. Para **Dispositivo Físico en red Wi-Fi (LAN)**, define en `android/local.properties`:
   ```properties
   finanza.api.url.dev=http://TU_IP_LAN:8080/api/v1/
   ```
4. Compilar APK Debug o Release:
   ```bash
   cd android
   ./gradlew assembleDebug
   # APK generado en: android/app/build/outputs/apk/debug/app-debug.apk
   ```

---

## Guías Detalladas
* [Guía de Configuración y Despliegue (Local, Dev LAN, Prod y Firma APK)](docs/deployment/SETUP_AND_DEPLOYMENT.md)
* [Guía de API REST `/api/v1/` e Idempotencia](docs/api/API_GUIDE.md)
* [Modelo de Base de Datos MySQL 8 y Script de Integridad](docs/database/README.md)
* [Seguridad, Reglas Contables y Pruebas](docs/qa/SECURITY_AND_VERIFICATION.md)
