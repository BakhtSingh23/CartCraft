-- ============================================================
-- CartCraft Enhanced Database Schema
-- Run this entire script against: db_cartcraft
-- ============================================================

-- 1. Users table (authentication & roles)
CREATE TABLE IF NOT EXISTS users (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(100)  NOT NULL,
    email        VARCHAR(150)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role         ENUM('ADMIN','CUSTOMER') NOT NULL DEFAULT 'CUSTOMER',
    created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Products table (keep existing columns, add description if missing)
CREATE TABLE IF NOT EXISTS products (
    product_id  INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(150)  NOT NULL,
    price       DOUBLE        NOT NULL,
    stock       INT           NOT NULL DEFAULT 0
);

-- 3. Cart table (unchanged from original)
CREATE TABLE IF NOT EXISTS cart (
    cart_id    INT AUTO_INCREMENT PRIMARY KEY,
    product_id INT    NOT NULL,
    quantity   INT    NOT NULL,
    total      DOUBLE NOT NULL,
    FOREIGN KEY (product_id) REFERENCES products(product_id)
);

-- 4. Drop & recreate orders + order_items with new schema
--    WARNING: removes old order data – comment out the DROPs to preserve it.
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;

CREATE TABLE orders (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    user_id        INT,
    total_amount   DOUBLE       NOT NULL,
    discount       DOUBLE       DEFAULT 0,
    final_amount   DOUBLE       NOT NULL,
    payment_method VARCHAR(50),
    status         VARCHAR(20)  DEFAULT 'COMPLETED',
    invoice_no     VARCHAR(50),
    created_at     TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE TABLE order_items (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    order_id   INT    NOT NULL,
    product_id INT    NOT NULL,
    quantity   INT    NOT NULL,
    price      DOUBLE NOT NULL,
    FOREIGN KEY (order_id)   REFERENCES orders(id),
    FOREIGN KEY (product_id) REFERENCES products(product_id)
);

-- ============================================================
-- Sample data: Register an admin through the UI after setup,
-- or use the default admin below (password = admin123).
--
-- To generate your own hash: run the app and use RegisterFrame
-- with role = ADMIN.
-- ============================================================
INSERT IGNORE INTO users (name, email, password_hash, role) VALUES
('Admin', 'admin@cartcraft.com',
 '$2a$12$K9RL1M2oY8LzJg4P3sQnVOoUZkC2BxYZVu0Kv5X3ZWwHp7LsGqK7i',
 'ADMIN');

-- Sample products (skip if you already have data)
INSERT IGNORE INTO products (name, price, stock) VALUES
('Wireless Headphones', 1499.00, 25),
('USB-C Hub',           899.00, 15),
('Mechanical Keyboard', 2299.00, 10),
('Gaming Mouse',        1199.00, 8),
('LED Desk Lamp',        599.00, 3),
('Webcam HD',           1099.00, 2),
('Portable Charger',    799.00,  20);
