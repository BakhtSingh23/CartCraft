package com.cartcraft.security;

/**
 * PasswordUtil – thin wrapper around BCrypt for hashing and verification.
 *
 * Provides a simple two-method API so the rest of the application never
 * touches BCrypt directly.
 *
 * Usage:
 *   String hash = PasswordUtil.hash("myPassword");
 *   boolean ok  = PasswordUtil.verify("myPassword", hash);
 */
public class PasswordUtil {

    /** Hash a plain-text password using BCrypt (cost factor 12). */
    public static String hash(String plainPassword) {
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(12));
    }

    /** Return true if plainPassword matches the stored BCrypt hash. */
    public static boolean verify(String plainPassword, String hashedPassword) {
        return BCrypt.checkpw(plainPassword, hashedPassword);
    }
}
