-- ============================================================================
-- Script de Verificación de Integridad del Modelo de Base de Datos FINANZA
-- Verifica tablas, tipos DECIMAL monetarios, constraints CHECK, FKs y seeds.
-- ============================================================================

-- 1. Verificar que todas las tablas existen con motor InnoDB y utf8mb4_unicode_ci
SELECT TABLE_NAME, ENGINE, TABLE_COLLATION
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
ORDER BY TABLE_NAME;

-- 2. Auditoría estricta: CERO columnas FLOAT o DOUBLE en toda la base de datos
SELECT TABLE_NAME, COLUMN_NAME, DATA_TYPE, COLUMN_TYPE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND DATA_TYPE IN ('float', 'double');

-- 3. Verificar precisión DECIMAL(19,4) y DECIMAL(19,8) en columnas monetarias/tasas
SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND DATA_TYPE = 'decimal'
ORDER BY TABLE_NAME, COLUMN_NAME;

-- 4. Verificar integridad de llaves foráneas
SELECT TABLE_NAME, CONSTRAINT_NAME, REFERENCED_TABLE_NAME, DELETE_RULE
FROM information_schema.REFERENTIAL_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = DATABASE()
ORDER BY TABLE_NAME, CONSTRAINT_NAME;

-- 5. Verificar restricciones CHECK
SELECT tc.TABLE_NAME, tc.CONSTRAINT_NAME, cc.CHECK_CLAUSE
FROM information_schema.TABLE_CONSTRAINTS tc
JOIN information_schema.CHECK_CONSTRAINTS cc
  ON tc.CONSTRAINT_SCHEMA = cc.CONSTRAINT_SCHEMA
 AND tc.CONSTRAINT_NAME = cc.CONSTRAINT_NAME
WHERE tc.CONSTRAINT_SCHEMA = DATABASE()
  AND tc.CONSTRAINT_TYPE = 'CHECK'
ORDER BY tc.TABLE_NAME, tc.CONSTRAINT_NAME;

-- 6. Verificar conteo de catálogos semilla (esquema en español V7)
SELECT 'tipos_transaccion' AS catalogo, COUNT(*) AS total FROM tipos_transaccion
UNION ALL
SELECT 'metodos_pago', COUNT(*) FROM metodos_pago
UNION ALL
SELECT 'categorias_ingreso', COUNT(*) FROM categorias WHERE tipo_flujo = 'INCOME' AND es_sistema = 1
UNION ALL
SELECT 'categorias_gasto', COUNT(*) FROM categorias WHERE tipo_flujo = 'EXPENSE' AND es_sistema = 1
UNION ALL
SELECT 'tipos_cambio', COUNT(*) FROM tipos_cambio;
