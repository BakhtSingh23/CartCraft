package com.cartcraft;

import com.cartcraft.db.DBConnection;
import com.cartcraft.db.DBInitializer;

import java.sql.*;
import java.util.Scanner;

/**
 * Main – Console-based fallback for CartCraft.
 *
 * Use this when the GUI cannot be launched.
 * Provides a text menu for browsing products, managing the cart,
 * and placing orders via the terminal.
 *
 * Run:  java -cp "bin;lib/mysql-connector-j-9.6.0.jar" com.cartcraft.Main
 */
public class Main {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        try {
            // Ensure tables exist
            DBInitializer.init();

            Connection con = DBConnection.getConnection();
            boolean running = true;

            while (running) {

                System.out.println("\n===== CARTCRAFT MENU =====");
                System.out.println("1. View Products");
                System.out.println("2. Add to Cart");
                System.out.println("3. View Cart & Checkout");
                System.out.println("4. Clear Cart");
                System.out.println("5. Remove Specific Item From Cart");
                System.out.println("6. Exit");
                System.out.print("Choose option: ");

                int choice = sc.nextInt();

                switch (choice) {
                    case 1: displayProducts(con);       break;
                    case 2: addToCart(con, sc);          break;
                    case 3: checkout(con, sc);           break;
                    case 4:
                        clearCart(con);
                        System.out.println("Cart cleared successfully!");
                        break;
                    case 5: removeSpecificItem(con, sc); break;
                    case 6:
                        running = false;
                        System.out.println("Thank you for using CartCraft!");
                        break;
                    default:
                        System.out.println("Invalid choice!");
                }
            }

            con.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ================= DISPLAY PRODUCTS =================
    public static void displayProducts(Connection con) throws Exception {
        Statement stmt = con.createStatement();
        ResultSet rs = stmt.executeQuery("SELECT * FROM products");

        System.out.println("\n===== AVAILABLE PRODUCTS =====");
        while (rs.next()) {
            System.out.println(
                    rs.getInt("product_id") + " | " +
                    rs.getString("name") + " | Rs. " +
                    rs.getDouble("price") + " | Stock: " +
                    rs.getInt("stock")
            );
        }
    }

    // ================= ADD TO CART =================
    public static void addToCart(Connection con, Scanner sc) throws Exception {
        System.out.print("Enter Product ID: ");
        int productId = sc.nextInt();

        System.out.print("Enter Quantity: ");
        int quantity = sc.nextInt();

        PreparedStatement ps = con.prepareStatement(
                "SELECT price, stock FROM products WHERE product_id = ?");
        ps.setInt(1, productId);
        ResultSet rs = ps.executeQuery();

        if (rs.next()) {
            double price = rs.getDouble("price");
            int stock    = rs.getInt("stock");

            if (stock >= quantity) {
                double total = price * quantity;

                PreparedStatement insertCart = con.prepareStatement(
                        "INSERT INTO cart (product_id, quantity, total) VALUES (?, ?, ?)");
                insertCart.setInt(1, productId);
                insertCart.setInt(2, quantity);
                insertCart.setDouble(3, total);
                insertCart.executeUpdate();

                PreparedStatement updateStock = con.prepareStatement(
                        "UPDATE products SET stock = stock - ? WHERE product_id = ?");
                updateStock.setInt(1, quantity);
                updateStock.setInt(2, productId);
                updateStock.executeUpdate();

                System.out.println("Product added to cart successfully!");
            } else {
                System.out.println("Not enough stock available!");
            }
        } else {
            System.out.println("Invalid Product ID!");
        }
    }

    // ================= VIEW CART & CHECKOUT =================
    public static void checkout(Connection con, Scanner sc) throws Exception {
        Statement stmt = con.createStatement();
        ResultSet rs = stmt.executeQuery(
                "SELECT c.product_id, p.name, c.quantity, c.total " +
                "FROM cart c JOIN products p ON c.product_id = p.product_id");

        double subtotal = 0;
        boolean hasItems = false;

        System.out.println("\n===== YOUR CART =====");
        while (rs.next()) {
            hasItems = true;
            System.out.println(
                    rs.getInt("product_id") + " | " +
                    rs.getString("name") + " | Qty: " +
                    rs.getInt("quantity") + " | Total: Rs. " +
                    rs.getDouble("total")
            );
            subtotal += rs.getDouble("total");
        }

        if (!hasItems) {
            System.out.println("Cart is empty!");
            return;
        }

        System.out.println("\nSubtotal: Rs. " + subtotal);
        System.out.print("Enter discount percentage (0 if none): ");
        double discountPercent = sc.nextDouble();

        double discountAmount = (subtotal * discountPercent) / 100;
        double finalAmount    = subtotal - discountAmount;

        System.out.println("Discount: Rs. " + discountAmount);
        System.out.println("Final Amount: Rs. " + finalAmount);

        System.out.print("Confirm order? (1 = Yes, 0 = No): ");
        int confirm = sc.nextInt();
        if (confirm != 1) {
            System.out.println("Order cancelled.");
            return;
        }

        // Generate a console invoice number
        String invoiceNo = "CONS-" + System.currentTimeMillis();

        // Insert into orders (new schema)
        PreparedStatement orderStmt = con.prepareStatement(
                "INSERT INTO orders (user_id, total_amount, discount, final_amount, " +
                "payment_method, status, invoice_no, created_at) " +
                "VALUES (NULL, ?, ?, ?, 'CONSOLE', 'COMPLETED', ?, NOW())",
                Statement.RETURN_GENERATED_KEYS);
        orderStmt.setDouble(1, subtotal);
        orderStmt.setDouble(2, discountAmount);
        orderStmt.setDouble(3, finalAmount);
        orderStmt.setString(4, invoiceNo);
        orderStmt.executeUpdate();

        ResultSet generatedKeys = orderStmt.getGeneratedKeys();
        int orderId = 0;
        if (generatedKeys.next()) {
            orderId = generatedKeys.getInt(1);
        }

        // Move cart items to order_items (new schema: price = per-unit price)
        PreparedStatement cartItems = con.prepareStatement(
                "SELECT c.product_id, c.quantity, p.price " +
                "FROM cart c JOIN products p ON c.product_id = p.product_id");
        ResultSet cartData = cartItems.executeQuery();

        while (cartData.next()) {
            PreparedStatement insertOrderItems = con.prepareStatement(
                    "INSERT INTO order_items (order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)");
            insertOrderItems.setInt(1, orderId);
            insertOrderItems.setInt(2, cartData.getInt("product_id"));
            insertOrderItems.setInt(3, cartData.getInt("quantity"));
            insertOrderItems.setDouble(4, cartData.getDouble("price"));
            insertOrderItems.executeUpdate();
        }

        // Clear cart
        con.createStatement().executeUpdate("DELETE FROM cart");

        System.out.println("\nOrder placed successfully!");
        System.out.println("Order ID : " + orderId);
        System.out.println("Invoice  : " + invoiceNo);
    }

    // ================= CLEAR ENTIRE CART =================
    public static void clearCart(Connection con) throws Exception {
        Statement stmt = con.createStatement();
        ResultSet rs = stmt.executeQuery("SELECT product_id, quantity FROM cart");

        while (rs.next()) {
            int productId = rs.getInt("product_id");
            int quantity  = rs.getInt("quantity");

            PreparedStatement restoreStock = con.prepareStatement(
                    "UPDATE products SET stock = stock + ? WHERE product_id = ?");
            restoreStock.setInt(1, quantity);
            restoreStock.setInt(2, productId);
            restoreStock.executeUpdate();
        }

        con.createStatement().executeUpdate("DELETE FROM cart");
        System.out.println("Cart cleared successfully! All items removed and stock restored.");
    }

    // ================= REMOVE SPECIFIC ITEM =================
    public static void removeSpecificItem(Connection con, Scanner sc) throws Exception {
        Statement stmt = con.createStatement();
        ResultSet rs = stmt.executeQuery(
                "SELECT c.cart_id, p.name, c.product_id, c.quantity " +
                "FROM cart c JOIN products p ON c.product_id = p.product_id");

        boolean hasItems = false;

        System.out.println("\n===== CART ITEMS =====");
        while (rs.next()) {
            hasItems = true;
            System.out.println(
                    rs.getInt("cart_id") + " | " +
                    rs.getString("name") + " | Qty: " +
                    rs.getInt("quantity")
            );
        }

        if (!hasItems) {
            System.out.println("Cart is empty!");
            return;
        }

        System.out.print("Enter Cart ID to remove: ");
        int cartId = sc.nextInt();

        PreparedStatement getItem = con.prepareStatement(
                "SELECT product_id, quantity FROM cart WHERE cart_id = ?");
        getItem.setInt(1, cartId);
        ResultSet itemData = getItem.executeQuery();

        if (itemData.next()) {
            int productId = itemData.getInt("product_id");
            int quantity  = itemData.getInt("quantity");

            PreparedStatement restoreStock = con.prepareStatement(
                    "UPDATE products SET stock = stock + ? WHERE product_id = ?");
            restoreStock.setInt(1, quantity);
            restoreStock.setInt(2, productId);
            restoreStock.executeUpdate();

            PreparedStatement deleteItem = con.prepareStatement(
                    "DELETE FROM cart WHERE cart_id = ?");
            deleteItem.setInt(1, cartId);
            deleteItem.executeUpdate();

            System.out.println("Item removed and stock restored!");
        } else {
            System.out.println("Invalid Cart ID!");
        }
    }
}
