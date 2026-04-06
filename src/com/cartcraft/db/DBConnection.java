package com.cartcraft.db;

import java.sql.Connection;
import java.sql.DriverManager;

/**
 * DBConnection – centralised database connection factory.
 *
 * Every DAO and utility class calls {@code DBConnection.getConnection()} to obtain
 * a JDBC connection to the MySQL database {@code db_cartcraft} running on localhost.
 *
 * Configuration:
 *   URL  : jdbc:mysql://localhost:3306/db_cartcraft
 *   User : root
 *   Pass : root
 */
public class DBConnection {

    private static final String URL  = "jdbc:mysql://localhost:3306/db_cartcraft";
    private static final String USER = "root";
    private static final String PASS = "root";

    /**
     * Open and return a new JDBC Connection.
     * Caller is responsible for closing it (use try-with-resources).
     */
    public static Connection getConnection() throws Exception {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}
