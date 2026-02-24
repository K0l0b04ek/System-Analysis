-- Таблица: Клиенты (с ролями)
CREATE TABLE IF NOT EXISTS customer (
                                        id BIGSERIAL PRIMARY KEY,
                                        email VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    role VARCHAR(20) DEFAULT 'USER'
    CHECK (role IN ('USER', 'ADMIN')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    );

-- Таблица: Фотографии
CREATE TABLE IF NOT EXISTS photo (
                                     id BIGSERIAL PRIMARY KEY,
                                     customer_id BIGINT REFERENCES customer(id) ON DELETE CASCADE,
    file_path VARCHAR(255) NOT NULL,
    original_name VARCHAR(255),
    file_size BIGINT,
    upload_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    );

-- Таблица: Заказы
CREATE TABLE IF NOT EXISTS orders (
                                      id BIGSERIAL PRIMARY KEY,
                                      customer_id BIGINT REFERENCES customer(id),
    status VARCHAR(20) DEFAULT 'NEW'
    CHECK (status IN ('NEW', 'PRINTING', 'READY', 'DONE', 'CANCELLED')),
    total_price DECIMAL(10,2),
    delivery_address VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    );

-- Таблица: Позиции заказа
CREATE TABLE IF NOT EXISTS order_item (
                                          id BIGSERIAL PRIMARY KEY,
                                          order_id BIGINT REFERENCES orders(id) ON DELETE CASCADE,
    photo_id BIGINT REFERENCES photo(id),
    print_format VARCHAR(10) CHECK (print_format IN ('10x15', '15x21', 'A4')),
    paper_type VARCHAR(20) DEFAULT 'glossy',
    quantity INTEGER DEFAULT 1,
    price DECIMAL(8,2) NOT NULL
    );

-- Индексы для ускорения поиска
CREATE INDEX IF NOT EXISTS idx_orders_customer ON orders(customer_id);
CREATE INDEX IF NOT EXISTS idx_orders_status ON orders(status);
CREATE INDEX IF NOT EXISTS idx_photo_customer ON photo(customer_id);
CREATE INDEX IF NOT EXISTS idx_customer_role ON customer(role);

-- Комментарии к таблицам
COMMENT ON TABLE customer IS 'Клиенты салона печати (с ролями USER/ADMIN)';
COMMENT ON COLUMN customer.role IS 'Роль пользователя: USER (клиент) или ADMIN (администратор)';
COMMENT ON TABLE photo IS 'Загруженные фотографии клиентов';
COMMENT ON TABLE orders IS 'Заказы на печать';
COMMENT ON TABLE order_item IS 'Позиции заказа (фото + параметры печати)';

-- ============================================
-- ПРЕДСТАВЛЕНИЯ (VIEWS)
-- ============================================

-- Представление: Активные заказы (с ролью клиента)
CREATE OR REPLACE VIEW active_orders AS
SELECT
    o.id AS order_id,
    c.email AS customer_email,
    c.role AS customer_role,
    c.phone AS customer_phone,
    o.status,
    o.total_price,
    o.delivery_address,
    o.created_at,
    COUNT(oi.id) AS items_count
FROM orders o
         JOIN customer c ON o.customer_id = c.id
         LEFT JOIN order_item oi ON o.id = oi.order_id
WHERE o.status NOT IN ('DONE', 'CANCELLED')
GROUP BY o.id, c.email, c.role, c.phone, o.status,
         o.total_price, o.delivery_address, o.created_at;

-- Представление: Статистика заказов по статусам
CREATE OR REPLACE VIEW order_statistics AS
SELECT
    status,
    COUNT(*) AS order_count,
    SUM(total_price) AS total_revenue,
    AVG(total_price) AS avg_order_value
FROM orders
GROUP BY status
ORDER BY order_count DESC;

-- Представление: Пользователи по ролям
CREATE OR REPLACE VIEW users_by_role AS
SELECT
    role,
    COUNT(*) AS user_count,
    ARRAY_AGG(email) AS emails
FROM customer
GROUP BY role
ORDER BY role;

-- ============================================
-- ПРОЦЕДУРЫ (PROCEDURES)
-- ============================================

-- Процедура: Изменение статуса заказа (с проверкой прав)
CREATE OR REPLACE PROCEDURE update_order_status(
    p_order_id BIGINT,
    p_new_status VARCHAR,
    p_user_id BIGINT DEFAULT NULL
)
LANGUAGE plpgsql
AS $$
DECLARE
v_user_role VARCHAR(20);
BEGIN
    -- Проверка прав (если передан user_id)
    IF p_user_id IS NOT NULL THEN
SELECT role INTO v_user_role FROM customer WHERE id = p_user_id;

IF v_user_role != 'ADMIN' THEN
            RAISE EXCEPTION 'Access denied: Only ADMIN can update order status';
END IF;
END IF;

    -- Проверка допустимого статуса
    IF p_new_status NOT IN ('NEW', 'PRINTING', 'READY', 'DONE', 'CANCELLED') THEN
        RAISE EXCEPTION 'Invalid status: %', p_new_status;
END IF;

    -- Обновление статуса
UPDATE orders
SET status = p_new_status
WHERE id = p_order_id;

RAISE NOTICE 'Order % status updated to %', p_order_id, p_new_status;
END;
$$;

-- Процедура: Удаление старых заказов (старше 30 дней, статус DONE)
CREATE OR REPLACE PROCEDURE cleanup_old_orders(
    p_days_old INTEGER DEFAULT 30
)
LANGUAGE plpgsql
AS $$
BEGIN
DELETE FROM orders
WHERE status = 'DONE'
  AND created_at < CURRENT_TIMESTAMP - (p_days_old || ' days')::INTERVAL;

RAISE NOTICE 'Cleaned up orders older than % days', p_days_old;
END;
$$;

-- Процедура: Назначить роль администратора (только через БД)
CREATE OR REPLACE PROCEDURE grant_admin_role(
    p_user_email VARCHAR(100)
)
LANGUAGE plpgsql
AS $$
BEGIN
UPDATE customer
SET role = 'ADMIN'
WHERE email = p_user_email;

IF FOUND THEN
        RAISE NOTICE 'User % granted ADMIN role', p_user_email;
ELSE
        RAISE EXCEPTION 'User not found: %', p_user_email;
END IF;
END;
$$;

-- ============================================
-- ФУНКЦИИ (FUNCTIONS)
-- ============================================

-- Функция: Расчёт стоимости заказа
CREATE OR REPLACE FUNCTION calculate_order_total(
    p_order_id BIGINT
)
RETURNS DECIMAL(10,2)
LANGUAGE plpgsql
AS $$
DECLARE
v_total DECIMAL(10,2);
BEGIN
SELECT COALESCE(SUM(price), 0)
INTO v_total
FROM order_item
WHERE order_id = p_order_id;

RETURN v_total;
END;
$$;

-- Функция: Количество активных заказов клиента
CREATE OR REPLACE FUNCTION get_customer_active_orders_count(
    p_customer_id BIGINT
)
RETURNS INTEGER
LANGUAGE plpgsql
AS $$
DECLARE
v_count INTEGER;
BEGIN
SELECT COUNT(*)
INTO v_count
FROM orders
WHERE customer_id = p_customer_id
  AND status NOT IN ('DONE', 'CANCELLED');

RETURN v_count;
END;
$$;

-- Функция: Проверка прав пользователя
CREATE OR REPLACE FUNCTION check_user_role(
    p_user_id BIGINT,
    p_required_role VARCHAR(20)
)
RETURNS BOOLEAN
LANGUAGE plpgsql
AS $$
DECLARE
v_user_role VARCHAR(20);
BEGIN
SELECT role INTO v_user_role FROM customer WHERE id = p_user_id;

IF v_user_role IS NULL THEN
        RETURN FALSE;
END IF;

    -- ADMIN имеет все права
    IF v_user_role = 'ADMIN' THEN
        RETURN TRUE;
END IF;

    -- Проверка точного совпадения роли
RETURN v_user_role = p_required_role;
END;
$$;

-- Функция: Получить роль пользователя
CREATE OR REPLACE FUNCTION get_user_role(
    p_user_id BIGINT
)
RETURNS VARCHAR(20)
LANGUAGE plpgsql
AS $$
DECLARE
v_role VARCHAR(20);
BEGIN
SELECT role INTO v_role FROM customer WHERE id = p_user_id;
RETURN COALESCE(v_role, 'UNKNOWN');
END;
$$;

-- ============================================
-- ПРИМЕРЫ ЗАПРОСОВ (для отчёта)
-- ============================================

-- Пример 1: Получить все заказы клиента с деталями
-- SELECT o.id, o.status, o.total_price, oi.print_format, oi.quantity
-- FROM orders o
-- JOIN order_item oi ON o.id = oi.order_id
-- WHERE o.customer_id = 1;

-- Пример 2: Статистика по доходам
-- SELECT * FROM order_statistics;

-- Пример 3: Вызов процедуры с проверкой прав
-- CALL update_order_status(1, 'PRINTING', 1);  -- 1 = ID админа

-- Пример 4: Проверка прав пользователя
-- SELECT check_user_role(1, 'ADMIN');  -- TRUE если ADMIN

-- Пример 5: Получить роль пользователя
-- SELECT get_user_role(1);  -- 'ADMIN' или 'USER'

-- Пример 6: Пользователи по ролям
-- SELECT * FROM users_by_role;

-- Пример 7: Активные заказы с ролями клиентов
-- SELECT * FROM active_orders;