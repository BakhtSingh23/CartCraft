package com.cartcraft.dao;

import com.cartcraft.db.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OrderDAO – handles saving completed orders and analytics queries.
 *
 * Order saving (transactional):
 *   1. Insert into orders (header) and get generated order ID
 *   2. Copy cart rows into order_items with per-item price
 *   3. Deduct product stock for each item
 *   4. Clear the cart table
 *
 * Analytics queries (used by AnalyticsPanel):
 *   - getTotalRevenue()      : SUM of final_amount
 *   - getTotalOrderCount()   : COUNT of completed orders
 *   - getMonthlyRevenue()    : monthly aggregation (last 12 months)
 *   - getProductSales()      : top 10 products by quantity sold
 *   - getMostSoldProduct()   : #1 product by quantity
 *   - getAllOrderRows()      : all orders for admin table view
 */
public class OrderDAO {

    // =========================================================
    // ORDER SAVING
    // =========================================================

    /**
     * Save a complete order to the database inside a single transaction.
     *
     * @param userId        logged-in user id (0 = guest)
     * @param totalAmount   cart subtotal before discount
     * @param discount      discount amount
     * @param finalAmount   amount actually charged
     * @param paymentMethod "UPI" | "CARD" | "COD"
     * @param invoiceNo     pre-generated invoice number
     * @return the new order id
     */
    public int saveOrder(int userId, double totalAmount, double discount,
                         double finalAmount, String paymentMethod, String invoiceNo)
            throws Exception {

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                int orderId = insertOrderHeader(con, userId, totalAmount,
                        discount, finalAmount, paymentMethod, invoiceNo);
                saveOrderItemsFromCart(con, orderId);
                con.createStatement().executeUpdate("DELETE FROM cart");
                con.commit();
                return orderId;
            } catch (Exception ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    private int insertOrderHeader(Connection con, int userId, double totalAmount,
                                   double discount, double finalAmount,
                                   String paymentMethod, String invoiceNo) throws SQLException {
        String sql = "INSERT INTO orders (user_id, total_amount, discount, final_amount, " +
                     "payment_method, status, invoice_no) VALUES (?, ?, ?, ?, ?, 'COMPLETED', ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (userId > 0) ps.setInt(1, userId); else ps.setNull(1, Types.INTEGER);
            ps.setDouble(2, totalAmount);
            ps.setDouble(3, discount);
            ps.setDouble(4, finalAmount);
            ps.setString(5, paymentMethod);
            ps.setString(6, invoiceNo);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (!keys.next()) throw new SQLException("No generated key for order");
            return keys.getInt(1);
        }
    }

    private void saveOrderItemsFromCart(Connection con, int orderId) throws SQLException {
        // NOTE: Stock was already deducted when the item was added to cart (CartCraftGUI.addToCart).
        // Here we only move cart rows into order_items — no stock change needed.
        String cartSql    = "SELECT c.product_id, c.quantity, p.price " +
                            "FROM cart c JOIN products p ON c.product_id = p.product_id";
        String insertItem = "INSERT INTO order_items (order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";

        try (Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(cartSql);
             PreparedStatement psItem = con.prepareStatement(insertItem)) {

            while (rs.next()) {
                int productId = rs.getInt("product_id");
                int qty       = rs.getInt("quantity");
                double price  = rs.getDouble("price");

                psItem.setInt(1, orderId);
                psItem.setInt(2, productId);
                psItem.setInt(3, qty);
                psItem.setDouble(4, price);
                psItem.executeUpdate();
            }
        }
    }

    // =========================================================
    // ANALYTICS QUERIES
    // =========================================================

    /** Total revenue from all completed orders. */
    public double getTotalRevenue() throws Exception {
        String sql = "SELECT COALESCE(SUM(final_amount), 0) FROM orders WHERE status = 'COMPLETED'";
        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    /** Total number of completed orders. */
    public int getTotalOrderCount() throws Exception {
        String sql = "SELECT COUNT(*) FROM orders WHERE status = 'COMPLETED'";
        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Monthly revenue for the last 12 months (key = "YYYY-MM"). */
    public Map<String, Double> getMonthlyRevenue() throws Exception {
        Map<String, Double> result = new LinkedHashMap<>();
        String sql = "SELECT DATE_FORMAT(created_at,'%Y-%m') AS month, " +
                     "SUM(final_amount) AS revenue " +
                     "FROM orders WHERE status = 'COMPLETED' " +
                     "GROUP BY month ORDER BY month DESC LIMIT 12";
        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            List<String[]> rows = new ArrayList<>();
            while (rs.next()) rows.add(new String[]{rs.getString("month"), rs.getString("revenue")});
            for (int i = rows.size() - 1; i >= 0; i--) {
                result.put(rows.get(i)[0], Double.parseDouble(rows.get(i)[1]));
            }
        }
        return result;
    }

    /** Product-wise total quantity sold (top 10 by qty descending). */
    public Map<String, Integer> getProductSales() throws Exception {
        Map<String, Integer> result = new LinkedHashMap<>();
        String sql = "SELECT p.name, SUM(oi.quantity) AS total_qty " +
                     "FROM order_items oi JOIN products p ON oi.product_id = p.product_id " +
                     "GROUP BY p.product_id, p.name ORDER BY total_qty DESC LIMIT 10";
        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) result.put(rs.getString("name"), rs.getInt("total_qty"));
        }
        return result;
    }

    /** Name of the most-sold product (by total quantity). Returns "N/A" if no orders. */
    public String getMostSoldProduct() throws Exception {
        String sql = "SELECT p.name FROM order_items oi " +
                     "JOIN products p ON oi.product_id = p.product_id " +
                     "GROUP BY oi.product_id, p.name ORDER BY SUM(oi.quantity) DESC LIMIT 1";
        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getString("name") : "N/A";
        }
    }

    /** Return all orders for the admin orders table view. */
    public List<Object[]> getAllOrderRows() throws Exception {
        List<Object[]> rows = new ArrayList<>();
        String sql = "SELECT o.id, u.name, o.final_amount, o.payment_method, " +
                     "o.status, o.invoice_no, o.created_at " +
                     "FROM orders o LEFT JOIN users u ON o.user_id = u.id " +
                     "ORDER BY o.created_at DESC";
        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                rows.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("name") != null ? rs.getString("name") : "Guest",
                        rs.getDouble("final_amount"),
                        rs.getString("payment_method"),
                        rs.getString("status"),
                        rs.getString("invoice_no"),
                        rs.getString("created_at")
                });
            }
        }
        return rows;
    }
}
