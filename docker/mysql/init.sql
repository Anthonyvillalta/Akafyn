-- Inicialización de esquema y permisos para MySQL 8.0 - Proyecto FINANZA
CREATE DATABASE IF NOT EXISTS finanza_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS finanza_test_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'finanza_app'@'%' IDENTIFIED BY 'FinanzaApp2026!';
GRANT ALL PRIVILEGES ON finanza_db.* TO 'finanza_app'@'%';
GRANT ALL PRIVILEGES ON finanza_test_db.* TO 'finanza_app'@'%';
FLUSH PRIVILEGES;
