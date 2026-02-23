-- ================================================================
-- SmartMart Database Schema
-- MySQL 8.0 Compatible
-- ================================================================

CREATE DATABASE IF NOT EXISTS smartmartdb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE smartmartdb;

-- ----------------------------------------------------------------
-- USERS TABLE
-- ----------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id              BIGINT NOT NULL AUTO_INCREMENT,
    first_name      VARCHAR(50) NOT NULL,
    last_name       VARCHAR(50) NOT NULL,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,
    phone           VARCHAR(20),
    role            ENUM('CUSTOMER', 'ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      DATETIME(6),
    PRIMARY KEY (id),
    INDEX idx_users_email (email),
    INDEX idx_users_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------
-- PRODUCTS TABLE
-- ----------------------------------------------------------------
CREATE TABLE IF NOT EXISTS products (
    id              BIGINT NOT NULL AUTO_INCREMENT,
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    price           DECIMAL(10,2) NOT NULL,
    stock_quantity  INT NOT NULL DEFAULT 0,
    category        VARCHAR(100) NOT NULL,
    image_url       VARCHAR(500),
    unit            VARCHAR(50),
    available       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      DATETIME(6),
    updated_at      DATETIME(6),
    PRIMARY KEY (id),
    INDEX idx_products_category (category),
    INDEX idx_products_available (available),
    INDEX idx_products_name (name),
    FULLTEXT INDEX ft_products_search (name, description, category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------
-- ORDERS TABLE
-- ----------------------------------------------------------------
CREATE TABLE IF NOT EXISTS orders (
    id              BIGINT NOT NULL AUTO_INCREMENT,
    user_id         BIGINT NOT NULL,
    total_amount    DECIMAL(10,2) NOT NULL,
    status          ENUM('PENDING','CONFIRMED','PROCESSING','SHIPPED','DELIVERED','CANCELLED') NOT NULL DEFAULT 'PENDING',
    delivery_address TEXT,
    payment_method  VARCHAR(50),
    payment_status  VARCHAR(50) DEFAULT 'PENDING',
    created_at      DATETIME(6),
    updated_at      DATETIME(6),
    PRIMARY KEY (id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_orders_user_id (user_id),
    INDEX idx_orders_status (status),
    INDEX idx_orders_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------
-- ORDER_ITEMS TABLE
-- ----------------------------------------------------------------
CREATE TABLE IF NOT EXISTS order_items (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    order_id    BIGINT NOT NULL,
    product_id  BIGINT NOT NULL,
    quantity    INT NOT NULL,
    unit_price  DECIMAL(10,2) NOT NULL,
    subtotal    DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE ON UPDATE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_order_items_order_id (order_id),
    INDEX idx_order_items_product_id (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------
-- VIEWS for reporting
-- ----------------------------------------------------------------
CREATE OR REPLACE VIEW v_order_summary AS
SELECT
    o.id AS order_id,
    CONCAT(u.first_name, ' ', u.last_name) AS customer_name,
    u.email AS customer_email,
    COUNT(oi.id) AS item_count,
    o.total_amount,
    o.status,
    o.payment_method,
    o.created_at
FROM orders o
JOIN users u ON o.user_id = u.id
JOIN order_items oi ON oi.order_id = o.id
GROUP BY o.id, u.first_name, u.last_name, u.email, o.total_amount, o.status, o.payment_method, o.created_at;

CREATE OR REPLACE VIEW v_product_sales AS
SELECT
    p.id,
    p.name,
    p.category,
    p.price,
    COALESCE(SUM(oi.quantity), 0) AS total_sold,
    COALESCE(SUM(oi.subtotal), 0) AS total_revenue
FROM products p
LEFT JOIN order_items oi ON p.id = oi.product_id
LEFT JOIN orders o ON oi.order_id = o.id AND o.status != 'CANCELLED'
GROUP BY p.id, p.name, p.category, p.price;

-- ----------------------------------------------------------------
-- Stored Procedures
-- ----------------------------------------------------------------
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS get_revenue_report(
    IN p_start_date DATETIME,
    IN p_end_date DATETIME
)
BEGIN
    SELECT
        DATE(created_at) AS order_date,
        COUNT(*) AS order_count,
        SUM(total_amount) AS daily_revenue
    FROM orders
    WHERE status != 'CANCELLED'
      AND created_at BETWEEN p_start_date AND p_end_date
    GROUP BY DATE(created_at)
    ORDER BY order_date;
END //
DELIMITER ;

-- ----------------------------------------------------------------
-- NOTE: Application seed data is inserted by DataInitializer.java
-- ----------------------------------------------------------------
