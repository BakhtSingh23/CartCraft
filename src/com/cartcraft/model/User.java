package com.cartcraft.model;

/**
 * User – model class representing a single row in the {@code users} table.
 *
 * Fields:
 *   id           : auto-increment primary key
 *   name         : display name
 *   email        : unique login email
 *   passwordHash : BCrypt hash of the user's password
 *   role         : "ADMIN" or "CUSTOMER"
 *   createdAt    : timestamp of account creation
 */
public class User {

    private int    id;
    private String name;
    private String email;
    private String passwordHash;
    private String role;          // "ADMIN" | "CUSTOMER"
    private String createdAt;

    public User() {}

    public User(int id, String name, String email, String passwordHash,
                String role, String createdAt) {
        this.id           = id;
        this.name         = name;
        this.email        = email;
        this.passwordHash = passwordHash;
        this.role         = role;
        this.createdAt    = createdAt;
    }

    // ---- Getters ----
    public int    getId()           { return id; }
    public String getName()         { return name; }
    public String getEmail()        { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole()         { return role; }
    public String getCreatedAt()    { return createdAt; }

    // ---- Setters ----
    public void setId(int id)                     { this.id = id; }
    public void setName(String name)              { this.name = name; }
    public void setEmail(String email)            { this.email = email; }
    public void setPasswordHash(String hash)      { this.passwordHash = hash; }
    public void setRole(String role)              { this.role = role; }
    public void setCreatedAt(String createdAt)    { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "User{id=" + id + ", name=" + name + ", role=" + role + "}";
    }
}
