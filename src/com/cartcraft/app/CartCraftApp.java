package com.cartcraft.app;

import com.cartcraft.db.DBInitializer;
import com.cartcraft.ui.LoginFrame;

import javax.swing.*;

/**
 * CartCraftApp – GUI entry point for the CartCraft application.
 *
 * Responsibilities:
 *   1. Set Look-and-Feel (FlatLaf → system fallback)
 *   2. Initialise the database schema via DBInitializer
 *   3. Launch LoginFrame on the EDT
 *
 * Run this class to start the graphical application.
 * For the console-only fallback, run com.cartcraft.Main instead.
 */
public class CartCraftApp {

    public static void main(String[] args) {
        // 1. Set Look & Feel
        try {
            UIManager.setLookAndFeel("com.formdev.flatlaf.FlatLightLaf");
        } catch (Exception e) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
        }

        // 2. Initialise DB tables (creates them if they don't exist)
        try {
            DBInitializer.init();
            System.out.println("[CartCraftApp] Database initialised successfully.");
        } catch (Exception e) {
            System.err.println("[CartCraftApp] DB init failed: " + e.getMessage());
            JOptionPane.showMessageDialog(null,
                    "Could not initialise the database.\n" + e.getMessage(),
                    "Startup Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        // 3. Launch Login screen on the Event Dispatch Thread
        SwingUtilities.invokeLater(LoginFrame::new);
    }
}
