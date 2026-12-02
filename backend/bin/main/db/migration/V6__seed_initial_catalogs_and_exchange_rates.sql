-- ============================================================================
-- V6: Catálogos Iniciales (Mercado Peruano - PEN) y Tipos de Cambio Base
-- ============================================================================

INSERT INTO transaction_types (id, code, name, balance_sign, counts_in_income_expense, description) VALUES
(1, 'INCOME',               'Ingreso',                       1, 1, 'Entrada de dinero que incrementa ingresos globales y saldo de cuenta'),
(2, 'EXPENSE',              'Gasto',                        -1, 1, 'Salida de dinero que incrementa gastos globales y reduce saldo de cuenta'),
(3, 'TRANSFER_OUT',         'Transferencia Saliente',       -1, 0, 'Salida por transferencia entre cuentas propias (excluida de gasto global)'),
(4, 'TRANSFER_IN',          'Transferencia Entrante',        1, 0, 'Entrada por transferencia entre cuentas propias (excluida de ingreso global)'),
(5, 'SAVINGS_CONTRIBUTION', 'Aporte a Objetivo de Ahorro',  -1, 0, 'Reserva hacia meta de ahorro desde cuenta (sin duplicar patrimonio)'),
(6, 'SAVINGS_WITHDRAWAL',   'Retiro de Objetivo de Ahorro',  1, 0, 'Retorno de fondos desde meta de ahorro hacia cuenta'),
(7, 'REVERSAL_CREDIT',      'Reverso Crédito',               1, 0, 'Contrapartida positiva por anulación de cargo/gasto'),
(8, 'REVERSAL_DEBIT',       'Reverso Débito',               -1, 0, 'Contrapartida negativa por anulación de abono/ingreso');

INSERT INTO payment_methods (code, name, active) VALUES
('CASH',           'Efectivo',                       1),
('DEBIT_CARD',     'Tarjeta de Débito',              1),
('CREDIT_CARD',    'Tarjeta de Crédito',             1),
('BANK_TRANSFER',  'Transferencia Bancaria',         1),
('DIGITAL_WALLET', 'Billetera Digital (Yape/Plin)',  1),
('OTHER',          'Otro',                           1);

-- Categorías iniciales de INGRESO (Sistema)
INSERT INTO categories (user_id, name, flow_type, icon_name, color_hex, is_system, active) VALUES
(NULL, 'Sueldo',         'INCOME', 'payments',          '#10B981', 1, 1),
(NULL, 'Negocio',        'INCOME', 'storefront',        '#14B8A6', 1, 1),
(NULL, 'Freelance',      'INCOME', 'laptop_mac',        '#3B82F6', 1, 1),
(NULL, 'Inversiones',    'INCOME', 'trending_up',       '#8B5CF6', 1, 1),
(NULL, 'Alquileres',     'INCOME', 'apartment',         '#06B6D4', 1, 1),
(NULL, 'Otros ingresos', 'INCOME', 'add_circle',        '#22C55E', 1, 1);

-- Categorías iniciales de GASTO (Sistema)
INSERT INTO categories (user_id, name, flow_type, icon_name, color_hex, is_system, active) VALUES
(NULL, 'Alimentación',    'EXPENSE', 'restaurant',       '#FF6B00', 1, 1),
(NULL, 'Transporte',      'EXPENSE', 'directions_car',   '#F59E0B', 1, 1),
(NULL, 'Vivienda',        'EXPENSE', 'home',             '#EC4899', 1, 1),
(NULL, 'Servicios',       'EXPENSE', 'bolt',             '#EAB308', 1, 1),
(NULL, 'Educación',       'EXPENSE', 'school',           '#6366F1', 1, 1),
(NULL, 'Salud',           'EXPENSE', 'medical_services', '#EF4444', 1, 1),
(NULL, 'Entretenimiento', 'EXPENSE', 'movie',            '#A855F7', 1, 1),
(NULL, 'Compras',         'EXPENSE', 'shopping_bag',     '#FB923C', 1, 1),
(NULL, 'Deudas',          'EXPENSE', 'credit_card',      '#DC2626', 1, 1),
(NULL, 'Suscripciones',   'EXPENSE', 'subscriptions',    '#0EA5E9', 1, 1),
(NULL, 'Otros',           'EXPENSE', 'more_horiz',       '#6B7280', 1, 1);

-- Tipos de cambio referenciales iniciales (PEN <-> USD <-> EUR)
INSERT INTO exchange_rates (base_currency, target_currency, rate, source, effective_at) VALUES
('USD', 'PEN', 3.75000000, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000'),
('PEN', 'USD', 0.26666667, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000'),
('EUR', 'PEN', 4.05000000, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000'),
('PEN', 'EUR', 0.24691358, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000'),
('EUR', 'USD', 1.08000000, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000'),
('USD', 'EUR', 0.92592593, 'SEED_REFERENTIAL', '2026-01-01 00:00:00.000000');
