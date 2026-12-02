# Guía de Despliegue en Producción — Akafyn (Render + TiDB Cloud Serverless + APK Release)

Esta guía te lleva paso a paso para poner en producción el backend de **Akafyn** en **Render** conectado a **TiDB Cloud Serverless** (tier gratuito permanente compatible con MySQL 8.0) y compilar tu **APK Release firmado**.

---

## Paso 1: Crear tu clúster en TiDB Cloud Serverless (Gratis permanente)

1. Entra a [tidbcloud.com](https://tidbcloud.com/) e inicia sesión (puedes usar GitHub o Google).
2. Haz clic en **Create Cluster** → elige el plan **Starter / Serverless (Free)** (5 GiB de almacenamiento, TLS incluido, sin fecha de expiración).
3. Elige la región más cercana (ej. **US East (N. Virginia)** para baja latencia con Render US East) y ponle nombre `akafyn-prod` → **Create**.
4. En ~30 segundos estará listo. Haz clic en **Connect** (arriba a la derecha):
   - En **Connect With**, elige **Java** o **General**.
   - Haz clic en **Generate Password** y guarda la contraseña (solo se muestra una vez).
   - Copia tus 4 datos:
     - `Host`: ej. `gateway01.us-east-1.prod.aws.tidbcloud.com` → será `DB_HOST`
     - `Port`: `4000` → será `DB_PORT`
     - `User`: ej. `2xAbCdEfGhIj.root` → será `DB_USER`
     - `Password`: *(la generada)* → será `DB_PASSWORD`

> No necesitas crear tablas ni base de datos a mano: `application-prod.yml` incluye `createDatabaseIfNotExist=true` (creará `finanza_db` automáticamente) y **Flyway** ejecutará `db/migration-tidb/V13__esquema_completo_akafyn_tidb.sql`, creando las 26 tablas + todos los catálogos peruanos iniciales en segundos.

---

## Paso 2: Subir el repo a GitHub y desplegar en Render

1. Sube este proyecto a un repositorio **privado** en GitHub.
   - `.gitignore` ya protege `android/local.properties`, `android/keystore.properties`, `android/keystore/*.jks`, `*.apk`, `.env` y `storage/`.
2. Entra a [dashboard.render.com](https://dashboard.render.com/) → **New +** → **Blueprint** → selecciona tu repositorio.
3. Render leerá automáticamente `render.yaml` (ya preconfigurado para **TiDB Cloud Serverless** con `DB_PORT=4000`, `DB_SSL_MODE=VERIFY_IDENTITY`, `FLYWAY_LOCATIONS=classpath:db/migration-tidb` y `JWT_SECRET` autogenerado). Solo te pedirá llenar los secretos (`sync: false`):

| Variable en Render | Qué poner |
| --- | --- |
| `DB_HOST` | `gateway01.us-east-1.prod.aws.tidbcloud.com` *(tu Host de TiDB)* |
| `DB_USER` | `xxxxxxxx.root` *(tu User exacto de TiDB)* |
| `DB_PASSWORD` | *(la contraseña que generaste en TiDB)* |
| `MAIL_USERNAME` | *(tu usuario SMTP de Brevo — o pon `MAIL_ENABLED=false` temporalmente)* |
| `MAIL_PASSWORD` | *(tu nueva clave SMTP rotada en Brevo)* |

*(Ya vienen prellenados en `render.yaml`: `DB_PORT=4000`, `DB_NAME=finanza_db`, `DB_SSL_MODE=VERIFY_IDENTITY`, `FLYWAY_LOCATIONS=classpath:db/migration-tidb`, `SPRING_PROFILES_ACTIVE=prod`).*

4. Haz clic en **Apply**. El primer build de Docker tarda ~4–6 minutos.
5. Cuando Render muestre **Live**, abre en tu navegador:
   ```
   https://<tu-servicio>.onrender.com/api/v1/health
   ```
   Debe responder JSON con `"status": "UP"`, y en los logs de Render verás:
   `Successfully applied 1 migration to schema finanza_db, now at version v13`.

> *(Recuerda cancelar/eliminar el servicio temporal de Aiven si no lo vas a usar).*

---

## Paso 3: Compilar tu APK Release firmado apuntando a Render

1. Abre `android/local.properties` y agrega tu URL HTTPS real de Render (terminada en `/api/v1/`):
   ```properties
   sdk.dir=D\:\\Herramientas\\Android
   finanza.api.url.dev=http://192.168.15.12:8080/api/v1/
   finanza.api.url.prod=https://<tu-servicio>.onrender.com/api/v1/
   ```
2. Ejecuta en PowerShell (con JDK 17):
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
   $env:PATH = "C:\Program Files\Java\jdk-17\bin;$env:PATH"
   Set-Location "d:\AKATEC\APP-FINANZAS\android"
   .\gradlew.bat :app:assembleRelease --no-daemon
   ```
3. Tu APK Release firmado quedará en:
   ```
   android/app/build/outputs/apk/release/app-release.apk
   ```
4. **Respalda tu firma**: guarda copia segura de `android/keystore/finanza-release.jks` y `android/keystore.properties`.
