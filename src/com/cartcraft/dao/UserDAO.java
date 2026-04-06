package com.cartcraft.dao;

import com.cartcraft.db.DBConnection;
import com.cartcraft.model.User;
import com.cartcraft.security.PasswordUtil;

import java.sql.*;

/**
 * UserDAO – database operations for the {@code users} table.
 *
 * Provides:
 *   - register()   : create a new user account (BCrypt-hashes the password)
 *   - login()      : authenticate by email + plain password, returns User or null
 *   - emailExists(): check if an email is already registered
 *
 * All queries use PreparedStatement to prevent SQL injection.
 */
public class UserDAO {

    /**
     * Register a new user.
     *
     * @param name     display name
     * @param email    unique email address
     * @param password plain-text password (will be BCrypt-hashed internally)
     * @param role     "ADMIN" or "CUSTOMER"
     * @return true on success
     * @throws Exception if the email already exists or a DB error occurs
     */
    public boolean register(String name, String email, String password, String role) throws Exception {
        if (name == null || name.isBlank())   throw new IllegalArgumentException("Name is required.");
        if (email == null || email.isBlank())  throw new IllegalArgumentException("Email is required.");
        if (!email.matches("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$"))
            throw new IllegalArgumentException("Invalid email format.");
        if (password == null || password.length() < 6)
            throw new IllegalArgumentException("Password must be at least 6 characters.");

        String hash = PasswordUtil.hash(password);

        String sql = "INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, hash);
            ps.setString(4, role);
            ps.executeUpdate();
            return true;
        }
    }

    /**
     * Authenticate a user by email and plain-text password.
     *
     * @return the matching User object, or null if credentials are invalid
     */
    public User login(String email, String password) throws Exception {
        if (email == null || password == null) return null;

        String sql = "SELECT * FROM users WHERE email = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String storedHash = rs.getString("password_hash");
                if (PasswordUtil.verify(password, storedHash)) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    /**
     * Return true if an account with the given email already exists.
     */
    public boolean emailExists(String email) throws Exception {
        String sql = "SELECT id FROM users WHERE email = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            return ps.executeQuery().next();
        }
    }

    /** Map the current ResultSet row to a User object. */
    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("role"),
                rs.getString("created_at")
        );
    }
}
