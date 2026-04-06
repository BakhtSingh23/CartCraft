package com.cartcraft.db;

import java.sql.*;

/**
 * DBInitializer – creates all required CartCraft tables on first run.
 *
 * Called once at application startup (from CartCraftApp.main or Main.main).
 * Uses CREATE TABLE IF NOT EXISTS so it is safe to call every time.
 *
 * If an old orders schema is detected (missing user_id column), the tables
 * are dropped and recreated with the correct schema.
 *
 * Also seeds sample products into the products table if it is empty.
 */
public class DBInitializer {

    /**
     * Verify / create all five tables and apply any necessary schema migration.
     */
    public static void init() {
        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement()) {

            // ---- users ----
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS users (" +
                "  id            INT AUTO_INCREMENT PRIMARY KEY," +
                "  name          VARCHAR(100)  NOT NULL," +
                "  email         VARCHAR(150)  NOT NULL UNIQUE," +
                "  password_hash VARCHAR(255)  NOT NULL," +
                "  role          ENUM('ADMIN','CUSTOMER') NOT NULL DEFAULT 'CUSTOMER'," +
                "  created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")"
            );

            // ---- products ----
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS products (" +
                "  product_id INT AUTO_INCREMENT PRIMARY KEY," +
                "  name       VARCHAR(150) NOT NULL," +
                "  price      DOUBLE       NOT NULL," +
                "  stock      INT          NOT NULL DEFAULT 0" +
                ")"
            );

            // ---- cart ----
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS cart (" +
                "  cart_id    INT AUTO_INCREMENT PRIMARY KEY," +
                "  product_id INT    NOT NULL," +
                "  quantity   INT    NOT NULL," +
                "  total      DOUBLE NOT NULL," +
                "  FOREIGN KEY (product_id) REFERENCES products(product_id)" +
                ")"
            );

            // ---- orders ----
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS orders (" +
                "  id             INT AUTO_INCREMENT PRIMARY KEY," +
                "  user_id        INT," +
                "  total_amount   DOUBLE      NOT NULL," +
                "  discount       DOUBLE      DEFAULT 0," +
                "  final_amount   DOUBLE      NOT NULL," +
                "  payment_method VARCHAR(50)," +
                "  status         VARCHAR(20) DEFAULT 'COMPLETED'," +
                "  invoice_no     VARCHAR(80)," +
                "  created_at     TIMESTAMP   DEFAULT CURRENT_TIMESTAMP," +
                "  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL" +
                ")"
            );

            // ---- order_items ----
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS order_items (" +
                "  id         INT AUTO_INCREMENT PRIMARY KEY," +
                "  order_id   INT    NOT NULL," +
                "  product_id INT    NOT NULL," +
                "  quantity   INT    NOT NULL," +
                "  price      DOUBLE NOT NULL," +
                "  FOREIGN KEY (order_id)   REFERENCES orders(id)," +
                "  FOREIGN KEY (product_id) REFERENCES products(product_id)" +
                ")"
            );

            // ---- migrate: detect old orders schema (missing user_id) ----
            ResultSet colCheck = con.createStatement().executeQuery(
                "SELECT COUNT(*) FROM information_schema.columns " +
                "WHERE table_schema = DATABASE() " +
                "AND table_name = 'orders' AND column_name = 'user_id'"
            );
            colCheck.next();
            if (colCheck.getInt(1) == 0) {
                System.out.println("[DBInitializer] Old orders schema detected. Recreating tables...");
                stmt.executeUpdate("SET FOREIGN_KEY_CHECKS=0");
                stmt.executeUpdate("DROP TABLE IF EXISTS order_items");
                stmt.executeUpdate("DROP TABLE IF EXISTS orders");
                stmt.executeUpdate("SET FOREIGN_KEY_CHECKS=1");

                stmt.executeUpdate(
                    "CREATE TABLE orders (" +
                    "  id             INT AUTO_INCREMENT PRIMARY KEY," +
                    "  user_id        INT," +
                    "  total_amount   DOUBLE      NOT NULL," +
                    "  discount       DOUBLE      DEFAULT 0," +
                    "  final_amount   DOUBLE      NOT NULL," +
                    "  payment_method VARCHAR(50)," +
                    "  status         VARCHAR(20) DEFAULT 'COMPLETED'," +
                    "  invoice_no     VARCHAR(80)," +
                    "  created_at     TIMESTAMP   DEFAULT CURRENT_TIMESTAMP," +
                    "  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL" +
                    ")"
                );
                stmt.executeUpdate(
                    "CREATE TABLE order_items (" +
                    "  id         INT AUTO_INCREMENT PRIMARY KEY," +
                    "  order_id   INT    NOT NULL," +
                    "  product_id INT    NOT NULL," +
                    "  quantity   INT    NOT NULL," +
                    "  price      DOUBLE NOT NULL," +
                    "  FOREIGN KEY (order_id)   REFERENCES orders(id)," +
                    "  FOREIGN KEY (product_id) REFERENCES products(product_id)" +
                    ")"
                );
                System.out.println("[DBInitializer] orders and order_items recreated with new schema.");
            }

            // ---- seed products if table is empty ----
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM products");
            rs.next();
            if (rs.getInt(1) == 0) {
                stmt.executeUpdate(
                    "INSERT INTO products (name, price, stock) VALUES" +
                    "('Wireless Headphones', 1499.00, 25)," +
                    "('USB-C Hub', 899.00, 15)," +
                    "('Mechanical Keyboard', 2299.00, 10)," +
                    "('Gaming Mouse', 1199.00, 8)," +
                    "('LED Desk Lamp', 599.00, 3)," +
                    "('Webcam HD', 1099.00, 2)," +
                    "('Portable Charger', 799.00, 20)"
                );
            }

            System.out.println("[DBInitializer] All tables verified/created.");

        } catch (Exception e) {
            System.err.println("[DBInitializer] ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
