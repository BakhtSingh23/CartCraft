package com.cartcraft.dao;

import com.cartcraft.db.DBConnection;
import com.cartcraft.model.Product;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * ProductDAO – CRUD operations for the {@code products} table.
 *
 * Used by the Admin Dashboard for product management and by the main
 * store GUI for reading available products.
 *
 * Methods:
 *   - getAllProducts()           : list all products (sorted by name)
 *   - getLowStockProducts(n)    : list products with stock below n
 *   - findById(id)              : single product lookup
 *   - addProduct(name,price,stock)  : insert new product
 *   - updateProduct(...)        : update name, price, stock
 *   - deleteProduct(id)         : remove product (fails if referenced in orders)
 *
 * All queries use PreparedStatement.
 */
public class ProductDAO {

    /** Return all products ordered by name. */
    public List<Product> getAllProducts() throws Exception {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT * FROM products ORDER BY name";
        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    /** Return products with stock below the given threshold. */
    public List<Product> getLowStockProducts(int threshold) throws Exception {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT * FROM products WHERE stock < ? ORDER BY stock";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, threshold);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    /**
     * Add a new product.
     *
     * @return the auto-generated product_id
     */
    public int addProduct(String name, double price, int stock) throws Exception {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Product name required.");
        if (price < 0)  throw new IllegalArgumentException("Price must be >= 0.");
        if (stock < 0)  throw new IllegalArgumentException("Stock must be >= 0.");

        String sql = "INSERT INTO products (name, price, stock) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setDouble(2, price);
            ps.setInt(3, stock);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            return keys.next() ? keys.getInt(1) : -1;
        }
    }

    /** Update a product's name, price, and stock. */
    public void updateProduct(int productId, String name, double price, int stock) throws Exception {
        String sql = "UPDATE products SET name = ?, price = ?, stock = ? WHERE product_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setDouble(2, price);
            ps.setInt(3, stock);
            ps.setInt(4, productId);
            ps.executeUpdate();
        }
    }

    /** Delete a product by ID. Will fail if referenced in order_items. */
    public void deleteProduct(int productId) throws Exception {
        String sql = "DELETE FROM products WHERE product_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.executeUpdate();
        }
    }

    /** Return a single product by ID, or null if not found. */
    public Product findById(int productId) throws Exception {
        String sql = "SELECT * FROM products WHERE product_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? mapRow(rs) : null;
        }
    }

    /** Map a ResultSet row to a Product. */
    private Product mapRow(ResultSet rs) throws SQLException {
        return new Product(
                rs.getInt("product_id"),
                rs.getString("name"),
                rs.getDouble("price"),
                rs.getInt("stock")
        );
    }
}
