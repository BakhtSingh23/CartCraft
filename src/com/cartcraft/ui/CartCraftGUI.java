package com.cartcraft.ui;

import com.cartcraft.db.DBConnection;
import com.cartcraft.model.User;
import com.cartcraft.session.SessionManager;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.*;
import java.text.NumberFormat;

/**
 * CartCraftGUI – Main shopping window for CUSTOMER role.
 *
 * Features:
 *   - Product browsing with live search
 *   - Cart management (add, remove, clear)
 *   - Checkout via PaymentDialog (UPI / Card / COD)
 *   - Styled with gradient header, modern table, shadow card
 *   - Logout redirects to LoginFrame
 */
public class CartCraftGUI extends JFrame {

    // Main UI components
    private JTable productTable;
    private DefaultTableModel productTableModel;
    private JTextField searchField;
    private JLabel cartSummaryLabel;
    private JPanel contentPanel;

    // Cart window components (recreated each time)
    private JDialog cartDialog;
    private JTable cartTable;
    private DefaultTableModel cartTableModel;

    // Formatters
    private static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance();
    static {
        CURRENCY.setMaximumFractionDigits(2);
    }

    public CartCraftGUI() {
        initLookAndFeel();
        initUI();
        loadProducts();
        updateCartSummary();
    }

    /** Try to set FlatLaf; fall back to system L&F if not available */
    private void initLookAndFeel() {
        try {
            UIManager.setLookAndFeel("com.formdev.flatlaf.FlatLightLaf");
            UIManager.put("Button.arc", 15);
            UIManager.put("Component.arc", 10);
            UIManager.put("ScrollBar.thumbArc", 10);
            UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        } catch (Exception e) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                // ignore
            }
        }
    }

    private void initUI() {
        setTitle("CartCraft - Crafted Convenience");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 750);
        setExtendedState(JFrame.MAXIMIZED_BOTH); // open maximized / full-screen
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);

        // Main panel with gradient background
        JPanel mainPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                int w = getWidth(), h = getHeight();
                Color color1 = new Color(100, 181, 246);  // light blue
                Color color2 = new Color(171, 146, 255);  // light purple
                GradientPaint gp = new GradientPaint(0, 0, color1, 0, h, color2);
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, w, h);
            }
        };
        mainPanel.setLayout(new BorderLayout());
        setContentPane(mainPanel);

        // ----- Header with title and search -----
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        headerPanel.setBorder(new EmptyBorder(20, 30, 10, 30));

        JLabel titleLabel = new JLabel("CartCraft");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 36));
        titleLabel.setForeground(new Color(255, 255, 255));
        headerPanel.add(titleLabel, BorderLayout.WEST);

        // Search field with icon
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        searchPanel.setOpaque(false);
        searchField = new JTextField(20);
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        searchField.putClientProperty("JTextField.placeholderText", "Search products...");
        searchField.setPreferredSize(new Dimension(250, 35));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filterProducts(); }
            public void removeUpdate(DocumentEvent e) { filterProducts(); }
            public void changedUpdate(DocumentEvent e) { filterProducts(); }
        });
        JLabel searchIcon = new JLabel("Search:");
        searchIcon.setFont(new Font("Segoe UI", Font.BOLD, 16));
        searchIcon.setForeground(Color.WHITE);
        searchIcon.setOpaque(false);
        searchIcon.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));

        // ---- Logged-in user name + Logout button ----
        User _currentUser = SessionManager.getInstance().getCurrentUser();
        if (_currentUser != null) {
            JLabel userLabel = new JLabel("User: " + _currentUser.getName());
            userLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            userLabel.setForeground(Color.WHITE);
            searchPanel.add(userLabel);

            JButton logoutBtn = new JButton("Logout");
            logoutBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
            logoutBtn.setForeground(Color.WHITE);
            logoutBtn.setBackground(new Color(244, 67, 54));
            logoutBtn.setOpaque(true);
            logoutBtn.setContentAreaFilled(true);
            logoutBtn.setBorderPainted(false);
            logoutBtn.setFocusPainted(false);
            logoutBtn.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
            logoutBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            logoutBtn.addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent _e) { logoutBtn.setBackground(new Color(200, 30, 30)); }
                public void mouseExited(MouseEvent _e)  { logoutBtn.setBackground(new Color(244, 67, 54)); }
            });
            logoutBtn.addActionListener(_ev -> {
                int _c = JOptionPane.showConfirmDialog(CartCraftGUI.this,
                        "Logout and return to the Login screen?",
                        "Logout", JOptionPane.YES_NO_OPTION);
                if (_c == JOptionPane.YES_OPTION) {
                    SessionManager.getInstance().logout();
                    dispose();
                    new LoginFrame();
                }
            });
            searchPanel.add(logoutBtn);
        }
        searchPanel.add(searchIcon);
        searchPanel.add(searchField);
        headerPanel.add(searchPanel, BorderLayout.EAST);

        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // ----- Main content panel (white card with shadow) -----
        contentPanel = new JPanel(new BorderLayout(15, 15));
        contentPanel.setBackground(Color.WHITE);
        contentPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(10, 30, 30, 30),
                new ShadowBorder(10, new Color(0, 0, 0, 50))
        ));
        mainPanel.add(contentPanel, BorderLayout.CENTER);

        // ----- Product table with modern styling -----
        productTableModel = new DefaultTableModel(new String[]{"ID", "Product Name", "Price (Rs.)", "Stock"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        productTable = new JTable(productTableModel);
        productTable.setRowHeight(35);
        productTable.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        productTable.setSelectionBackground(new Color(33, 150, 243));
        productTable.setSelectionForeground(Color.WHITE);
        productTable.setShowVerticalLines(false);
        productTable.setIntercellSpacing(new Dimension(0, 0));

        // Center-align ID and Stock columns
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        productTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer); // ID
        productTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer); // Stock

        // Price column right-aligned with currency format
        DefaultTableCellRenderer priceRenderer = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object value) {
                if (value instanceof Number) {
                    setText(CURRENCY.format(value));
                } else {
                    setText(value != null ? value.toString() : "");
                }
            }
        };
        priceRenderer.setHorizontalAlignment(JLabel.RIGHT);
        productTable.getColumnModel().getColumn(2).setCellRenderer(priceRenderer);

        // Stripe the table rows
        productTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                        boolean isSelected, boolean hasFocus,
                                                        int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(245, 245, 245));
                }
                return c;
            }
        });

        // Header styling with custom renderer
        JTableHeader header = productTable.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 15));
        header.setPreferredSize(new Dimension(header.getWidth(), 40));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                        boolean isSelected, boolean hasFocus,
                                                        int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setBackground(new Color(63, 81, 181));
                lbl.setForeground(Color.WHITE);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 15));
                lbl.setHorizontalAlignment(JLabel.CENTER);
                lbl.setOpaque(true);
                lbl.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, new Color(80, 100, 200)));
                return lbl;
            }
        });

        JScrollPane tableScroll = new JScrollPane(productTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)));
        contentPanel.add(tableScroll, BorderLayout.CENTER);

        // ----- Bottom panel: cart summary + action buttons -----
        JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));
        bottomPanel.setBackground(Color.WHITE);
        bottomPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

        // Cart summary label
        cartSummaryLabel = new JLabel("Cart: 0 items | Subtotal: Rs.0.00");
        cartSummaryLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        cartSummaryLabel.setForeground(new Color(33, 33, 33));
        bottomPanel.add(cartSummaryLabel, BorderLayout.WEST);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        buttonPanel.setBackground(Color.WHITE);

        JButton addBtn = createButton("+ Add to Cart", new Color(76, 175, 80));
        JButton viewCartBtn = createButton("View Cart", new Color(33, 150, 243));
        JButton checkoutBtn = createButton("Checkout", new Color(255, 152, 0));
        JButton clearCartBtn = createButton("Clear Cart", new Color(244, 67, 54));
        JButton exitBtn = createButton("Exit", new Color(96, 125, 139));

        buttonPanel.add(addBtn);
        buttonPanel.add(viewCartBtn);
        buttonPanel.add(checkoutBtn);
        buttonPanel.add(clearCartBtn);
        buttonPanel.add(exitBtn);

        bottomPanel.add(buttonPanel, BorderLayout.EAST);
        contentPanel.add(bottomPanel, BorderLayout.SOUTH);

        // ----- Status bar -----
        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 5));
        statusBar.setBackground(new Color(240, 240, 240));
        statusBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY));
        JLabel statusLabel = new JLabel("Ready");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusBar.add(statusLabel);
        mainPanel.add(statusBar, BorderLayout.SOUTH);

        // ----- Action listeners -----
        addBtn.addActionListener(e -> addToCart());
        viewCartBtn.addActionListener(e -> viewCart());
        checkoutBtn.addActionListener(e -> checkout());
        clearCartBtn.addActionListener(e -> clearCart());
        exitBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to exit?",
                    "Exit CartCraft",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            if (confirm == JOptionPane.YES_OPTION) {
                System.exit(0);
            }
        });

        setVisible(true);
    }

    /** Helper to create consistent buttons with modern colours */
    private JButton createButton(String text, Color bgColor) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setForeground(Color.WHITE);
        btn.setBackground(bgColor);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { btn.setBackground(bgColor.darker()); }
            @Override
            public void mouseExited(MouseEvent e)  { btn.setBackground(bgColor); }
        });
        return btn;
    }

    /** Load products from database into table */
    private void loadProducts() {
        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM products")) {

            productTableModel.setRowCount(0);
            while (rs.next()) {
                productTableModel.addRow(new Object[]{
                        rs.getInt("product_id"),
                        rs.getString("name"),
                        rs.getDouble("price"),
                        rs.getInt("stock")
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Error loading products: " + e.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Filter products based on search text */
    private void filterProducts() {
        String query = searchField.getText().trim().toLowerCase();
        try (Connection con = DBConnection.getConnection()) {
            String sql = "SELECT * FROM products WHERE LOWER(name) LIKE ?";
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setString(1, "%" + query + "%");
            ResultSet rs = ps.executeQuery();

            productTableModel.setRowCount(0);
            while (rs.next()) {
                productTableModel.addRow(new Object[]{
                        rs.getInt("product_id"),
                        rs.getString("name"),
                        rs.getDouble("price"),
                        rs.getInt("stock")
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Update the cart summary label (item count & subtotal) */
    private void updateCartSummary() {
        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*), SUM(total) FROM cart")) {

            if (rs.next()) {
                int count = rs.getInt(1);
                double subtotal = rs.getDouble(2);
                cartSummaryLabel.setText(String.format("Cart: %d item%s | Subtotal: Rs.%.2f",
                        count, count == 1 ? "" : "s", subtotal));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Add selected product to cart */
    private void addToCart() {
        int row = productTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a product first.",
                    "No Selection",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int productId = (int) productTableModel.getValueAt(row, 0);
        String productName = (String) productTableModel.getValueAt(row, 1);
        int availableStock = (int) productTableModel.getValueAt(row, 3);

        String input = JOptionPane.showInputDialog(this,
                "Enter quantity for '" + productName + "' (max " + availableStock + "):",
                "Add to Cart",
                JOptionPane.QUESTION_MESSAGE);
        if (input == null) return;

        int qty;
        try {
            qty = Integer.parseInt(input.trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid number.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (qty <= 0 || qty > availableStock) {
            JOptionPane.showMessageDialog(this,
                    "Quantity must be between 1 and " + availableStock + ".",
                    "Invalid Quantity", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            // Get price
            PreparedStatement psPrice = con.prepareStatement("SELECT price FROM products WHERE product_id = ?");
            psPrice.setInt(1, productId);
            ResultSet rsPrice = psPrice.executeQuery();
            if (!rsPrice.next()) {
                JOptionPane.showMessageDialog(this, "Product not found.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            double price = rsPrice.getDouble("price");
            double total = price * qty;

            // Insert into cart
            PreparedStatement psInsert = con.prepareStatement(
                    "INSERT INTO cart (product_id, quantity, total) VALUES (?, ?, ?)");
            psInsert.setInt(1, productId);
            psInsert.setInt(2, qty);
            psInsert.setDouble(3, total);
            psInsert.executeUpdate();

            // Update stock
            PreparedStatement psUpdate = con.prepareStatement(
                    "UPDATE products SET stock = stock - ? WHERE product_id = ?");
            psUpdate.setInt(1, qty);
            psUpdate.setInt(2, productId);
            psUpdate.executeUpdate();

            JOptionPane.showMessageDialog(this,
                    "Successfully added " + qty + " x " + productName + " to cart!",
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            loadProducts();
            updateCartSummary();

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Database error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Display the cart in a modern dialog */
    private void viewCart() {
        if (cartDialog != null && cartDialog.isVisible()) {
            cartDialog.toFront();
            return;
        }

        cartDialog = new JDialog(this, "Your Cart", true);
        cartDialog.setSize(700, 500);
        cartDialog.setLocationRelativeTo(this);
        cartDialog.setLayout(new BorderLayout(10, 10));

        // ---- Cart table ----
        cartTableModel = new DefaultTableModel(new String[]{"Cart ID", "Product", "Qty", "Total (Rs.)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        cartTable = new JTable(cartTableModel);
        cartTable.setRowHeight(30);
        cartTable.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        cartTable.setSelectionBackground(new Color(33, 150, 243));
        cartTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));

        // Right-align total column
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(JLabel.RIGHT);
        cartTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);

        JScrollPane scroll = new JScrollPane(cartTable);
        scroll.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        cartDialog.add(scroll, BorderLayout.CENTER);

        // ---- Bottom panel with subtotal and action buttons ----
        JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));
        bottomPanel.setBorder(new EmptyBorder(0, 10, 10, 10));

        JLabel subtotalLabel = new JLabel();
        subtotalLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        bottomPanel.add(subtotalLabel, BorderLayout.WEST);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        JButton removeBtn  = createButton("Remove Selected", new Color(244, 67, 54));
        JButton clearBtn   = createButton("Clear Cart", new Color(255, 152, 0));
        JButton closeBtn   = createButton("Close", new Color(100, 100, 100));

        removeBtn.addActionListener(e -> {
            int r = cartTable.getSelectedRow();
            if (r == -1) {
                JOptionPane.showMessageDialog(cartDialog,
                        "Please select an item to remove.", "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int cartId = (int) cartTableModel.getValueAt(r, 0);
            removeFromCart(cartId);
            refreshCartDialog();
        });

        clearBtn.addActionListener(e -> clearCart());
        closeBtn.addActionListener(e -> cartDialog.dispose());

        btnPanel.add(removeBtn);
        btnPanel.add(clearBtn);
        btnPanel.add(closeBtn);
        bottomPanel.add(btnPanel, BorderLayout.EAST);

        cartDialog.add(bottomPanel, BorderLayout.SOUTH);

        refreshCartDialog();
        cartDialog.setVisible(true);
    }

    /** Refresh the cart dialog content and update subtotal */
    private void refreshCartDialog() {
        if (cartDialog == null) return;

        cartTableModel.setRowCount(0);
        double subtotal = 0;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT c.cart_id, p.name, c.quantity, c.total " +
                     "FROM cart c JOIN products p ON c.product_id = p.product_id")) {

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int cartId   = rs.getInt("cart_id");
                String name  = rs.getString("name");
                int qty      = rs.getInt("quantity");
                double total = rs.getDouble("total");
                cartTableModel.addRow(new Object[]{cartId, name, qty, total});
                subtotal += total;
            }

            // Update subtotal label in dialog
            Component bottom = cartDialog.getContentPane().getComponent(1); // BorderLayout.SOUTH
            if (bottom instanceof JPanel) {
                JLabel subtotalLabel = (JLabel) ((JPanel) bottom).getComponent(0);
                subtotalLabel.setText(String.format("Subtotal: Rs.%.2f", subtotal));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Remove an item from cart by cart_id and restore stock */
    private void removeFromCart(int cartId) {
        try (Connection con = DBConnection.getConnection()) {
            PreparedStatement psGet = con.prepareStatement(
                    "SELECT product_id, quantity FROM cart WHERE cart_id = ?");
            psGet.setInt(1, cartId);
            ResultSet rs = psGet.executeQuery();
            if (rs.next()) {
                int productId = rs.getInt("product_id");
                int qty       = rs.getInt("quantity");

                // Restore stock
                PreparedStatement psRestore = con.prepareStatement(
                        "UPDATE products SET stock = stock + ? WHERE product_id = ?");
                psRestore.setInt(1, qty);
                psRestore.setInt(2, productId);
                psRestore.executeUpdate();

                // Delete from cart
                PreparedStatement psDelete = con.prepareStatement(
                        "DELETE FROM cart WHERE cart_id = ?");
                psDelete.setInt(1, cartId);
                psDelete.executeUpdate();

                JOptionPane.showMessageDialog(cartDialog,
                        "Item removed and stock restored.", "Removed", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Clear the entire cart (with confirmation) */
    private void clearCart() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to empty your cart?",
                "Clear Cart", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection con = DBConnection.getConnection()) {
            // First restore all stock
            Statement stmt = con.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT product_id, quantity FROM cart");
            while (rs.next()) {
                int pid = rs.getInt("product_id");
                int qty = rs.getInt("quantity");
                PreparedStatement psRestore = con.prepareStatement(
                        "UPDATE products SET stock = stock + ? WHERE product_id = ?");
                psRestore.setInt(1, qty);
                psRestore.setInt(2, pid);
                psRestore.executeUpdate();
            }

            // Then delete all cart entries
            stmt.executeUpdate("DELETE FROM cart");

            JOptionPane.showMessageDialog(this,
                    "Cart has been cleared.", "Cart Cleared", JOptionPane.INFORMATION_MESSAGE);

            loadProducts();
            updateCartSummary();
            if (cartDialog != null && cartDialog.isVisible()) {
                refreshCartDialog();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Process checkout using PaymentDialog (UPI / Credit-Debit Card / COD).
     * The dialog handles payment simulation, DB save, stock reduction and invoice generation.
     */
    private void checkout() {
        try (Connection con = DBConnection.getConnection()) {
            // 1. Ensure cart has items
            Statement stmt = con.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM cart");
            rs.next();
            if (rs.getInt(1) == 0) {
                JOptionPane.showMessageDialog(this,
                        "Your cart is empty.", "Checkout", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 2. Calculate subtotal
            rs = stmt.executeQuery("SELECT SUM(total) FROM cart");
            rs.next();
            double subtotal = rs.getDouble(1);

            // 3. Optional discount
            String discInput = JOptionPane.showInputDialog(this,
                    "Enter discount percentage (0 for none):",
                    "Discount", JOptionPane.QUESTION_MESSAGE);
            if (discInput == null) return;

            double discountPercent;
            try {
                discountPercent = Double.parseDouble(discInput.trim());
                if (discountPercent < 0 || discountPercent > 100) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this,
                        "Enter a valid discount between 0 and 100.",
                        "Invalid Discount", JOptionPane.ERROR_MESSAGE);
                return;
            }

            double discountAmount = subtotal * discountPercent / 100;
            double finalAmount    = subtotal - discountAmount;

            // 4. Open PaymentDialog
            PaymentDialog pd = new PaymentDialog(this, subtotal, discountAmount, finalAmount);

            // 5. Refresh UI once the dialog closes
            if (pd.isOrderSaved()) {
                JOptionPane.showMessageDialog(this,
                        String.format("Order placed!\nInvoice: %s\nAmount paid: Rs.%.2f",
                                pd.getInvoiceNo(), finalAmount),
                        "Order Confirmed", JOptionPane.INFORMATION_MESSAGE);
                loadProducts();
                updateCartSummary();
                if (cartDialog != null && cartDialog.isVisible()) {
                    cartDialog.dispose();
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Checkout error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ------------------------------------------------------------------------
    // Custom border with a simple drop shadow
    // ------------------------------------------------------------------------
    private static class ShadowBorder extends AbstractBorder {
        private final int shadowSize;
        private final Color shadowColor;

        ShadowBorder(int shadowSize, Color shadowColor) {
            this.shadowSize = shadowSize;
            this.shadowColor = shadowColor;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(shadowColor);
            for (int i = 1; i <= shadowSize; i++) {
                g2.setColor(new Color(shadowColor.getRed(), shadowColor.getGreen(), shadowColor.getBlue(),
                        (shadowSize - i) * 10));
                g2.fillRoundRect(x + i, y + i, width - i * 2, height - i * 2, 20, 20);
            }
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(0, 0, shadowSize, shadowSize);
        }
    }

    // ------------------------------------------------------------------------
    // Main entry point – opens the Login screen first.
    // ------------------------------------------------------------------------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame());
    }
}
