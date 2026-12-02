# Guía de Configuración, Despliegue y Generación de APK — FINANZA

Este manual detalla cómo ejecutar **FINANZA** en los tres escenarios soportados: **`local`**, **`dev` (dispositivo físico en LAN)** y **`prod` (Docker Full Stack + HTTPS + APK Release firmada)**.

---

## 1. Requisitos Previos
* **JDK 17** (`C:\Program Files\Java\jdk-17` o OpenJDK 17 LTS).
  > [!IMPORTANT]
  > En Windows, si tienes instalada otra versión de Java en `PATH` (por ejemplo JDK 25), exporta `JAVA_HOME` hacia JDK 17 antes de ejecutar `./gradlew`.
* **Android SDK** con `compileSdk = 35` y `build-tools 35.0.0`.
* **Docker Desktop / Docker Engine** con Compose v2 (para despliegue contenerizado) o **MySQL Server 8.0**.

---

## 2. Entorno `local` (Desarrollo con Emulador Android)

### 2.1 Base de datos + Backend local
Opción A — Solo MySQL en Docker + Backend con Gradle:
```bash
cd docker
docker compose up -d mysql

cd ../backend
# Windows PowerShell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
.\gradlew.bat bootRun --args='--spring.profiles.active=local'
```

Opción B — Stack completo en Docker (MySQL 8 + Backend + Mailpit para pruebas OTP):
```bash
cd docker
cp .env.example .env
docker compose --profile dev up -d --build
```
* **API Health:** `http://localhost:8080/api/v1/health`
* **Swagger UI:** `http://localhost:8080/swagger-ui.html`
* **Mailpit UI (para ver códigos OTP de 6 dígitos en local/dev):** `http://localhost:8025` (configurar `MAIL_ENABLED=true` en `docker/.env`).

### 2.2 Android en Emulador
1. Copia `android/local.properties.example` → `android/local.properties`.
2. Ajusta `sdk.dir` hacia tu Android SDK local.
3. No es necesario cambiar la URL: en `debug` utiliza `http://10.0.2.2:8080/api/v1/`, ya habilitada en `network_security_config.xml`.
4. Genera e instala el APK Debug:
   ```bash
   cd android
   .\gradlew.bat assembleDebug
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   ```

---

## 3. Entorno `dev` (Dispositivo Físico en la Misma Red Wi-Fi / LAN)

Los teléfonos físicos **no pueden resolver `localhost` ni `10.0.2.2`** de tu PC. Sigue estos 4 pasos:

1. **Obtén la IP LAN** de tu computadora (ejemplo `192.168.1.50` con `ipconfig` / `ifconfig`).
2. **Habilita tu IP en `network_security_config.xml`**:
   Verifica que `android/app/src/main/res/xml/network_security_config.xml` contenga tu IP dentro de `<domain-config cleartextTrafficPermitted="true">`:
   ```xml
   <domain includeSubdomains="false">192.168.1.50</domain>
   ```
3. **Configura `android/local.properties`**:
   ```properties
   finanza.api.url.dev=http://192.168.1.50:8080/api/v1/
   ```
4. **Habilita CORS y puerto 8080**:
   * Asegúrate de permitir tráfico entrante TCP en el puerto `8080` en el Firewall del sistema operativo.
   * Si consumes desde otra origem web o IP, agrega el origen a `CORS_ALLOWED_ORIGINS`.
   * Recompila e instala:
     ```bash
     cd android
     .\gradlew.bat installDebug
     ```

---

## 4. Entorno `prod` (Contenedores Docker + TLS + APK Release Firmada)

### 4.1 Variables obligatorias de Producción Backend (`docker/.env`)
Configura un archivo `.env` seguro fuera de control de versiones:
```dotenv
SPRING_PROFILES_ACTIVE=prod
DB_HOST=mysql # o endpoint MySQL administrado
DB_PORT=3306
MYSQL_DATABASE=finanza_db
MYSQL_USER=finanza_app
MYSQL_PASSWORD=GENERAR_PASSWORD_FUERTE_MYSQL
MYSQL_ROOT_PASSWORD=GENERAR_PASSWORD_ROOT_FUERTE
# Si MySQL interno está en red privada Docker sin SSL usa false; en nube gestionada (RDS/Cloud SQL) mantén true
DB_USE_SSL=true
DB_REQUIRE_SSL=true
DB_ALLOW_PUBLIC_KEY_RETRIEVAL=false

# Secreto HMAC >= 256 bits (mínimo 32 caracteres aleatorios): openssl rand -base64 48
JWT_SECRET=REEMPLAZAR_POR_SECRETO_ALEATORIO_MIN_48_BYTES

CORS_ALLOWED_ORIGINS=https://app.finanza.pe
SWAGGER_ENABLED=false

# SMTP real para envío OTP y alertas por correo
MAIL_ENABLED=true
MAIL_HOST=smtp.tudominio.com
MAIL_PORT=587
MAIL_USERNAME=noreply@finanza.pe
MAIL_PASSWORD=PASSWORD_APP_SMTP
MAIL_SMTP_AUTH=true
MAIL_SMTP_STARTTLS=true
MAIL_FROM=FINANZA <noreply@finanza.pe>
```
> [!WARNING]
> En producción, expón el backend únicamente detrás de un *reverse proxy* HTTPS (Nginx, Caddy o Traefik) con certificado TLS válido (`https://api.finanza.pe`). `network_security_config.xml` rechaza conexiones HTTP en cualquier dominio público por seguridad financiera.

Levantar en producción:
```bash
cd docker
docker compose up -d --build mysql backend
```

### 4.2 Generar Keystore y Compilar APK Release Firmada
1. Genera un almacén PKCS12/JKS con `keytool` (conserva este archivo en lugar seguro y fuera de Git):
   ```bash
   mkdir -p android/keystore
   keytool -genkeypair -v \
     -keystore android/keystore/finanza-release.jks \
     -alias finanza_release \
     -keyalg RSA -keysize 4096 -validity 10000
   ```
2. Copia `android/keystore.properties.example` → `android/keystore.properties` y completa tus credenciales (o inyecta `FINANZA_KEYSTORE_FILE`, `FINANZA_KEYSTORE_PASSWORD`, `FINANZA_KEY_ALIAS`, `FINANZA_KEY_PASSWORD` en CI/CD).
3. Define la URL HTTPS de producción en `android/local.properties` o mediante `FINANZA_API_URL_PROD`:
   ```properties
   finanza.api.url.prod=https://api.finanza.pe/api/v1/
   ```
4. Compila el APK Release (con **R8 minify**, **shrinkResources** y firma v2/v3) y verifica su firma:
   ```bash
   cd android
   .\gradlew.bat assembleRelease
   apksigner verify --verbose app\build\outputs\apk\release\app-release.apk
   ```
   El ejecutable instalable queda generado en `android/app/build/outputs/apk/release/app-release.apk`.
