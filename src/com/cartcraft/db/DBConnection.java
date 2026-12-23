package com.cartcraft.db;

import java.sql.Connection;
import java.sql.DriverManager;

/**
 * DBConnection – centralised database connection factory.
 *
 * Every DAO and utility class calls {@code DBConnection.getConnection()} to obtain
 * a JDBC connection to the MySQL database {@code db_cartcraft} running on localhost.
 *
 * Configuration (environment variables, with local defaults):
 *   CRAFTCRAFT_DB_URL  : jdbc:mysql://localhost:3306/db_cartcraft
 *   CRAFTCRAFT_DB_USER : root
 *   CRAFTCRAFT_DB_PASS : (empty)
 *
 * Set the three variables to point the app at your own database without
 * editing this file. Do not commit real credentials here.
 */
public class DBConnection {

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isEmpty()) ? fallback : value;
    }

    private static final String URL  = env("CRAFTCRAFT_DB_URL",  "jdbc:mysql://localhost:3306/db_cartcraft");
    private static final String USER = env("CRAFTCRAFT_DB_USER", "root");
    private static final String PASS = env("CRAFTCRAFT_DB_PASS", "");

    /**
     * Open and return a new JDBC Connection.
     * Caller is responsible for closing it (use try-with-resources).
     */
    public static Connection getConnection() throws Exception {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}
