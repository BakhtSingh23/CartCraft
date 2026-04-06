package com.cartcraft.ui;

import com.cartcraft.dao.OrderDAO;
import com.cartcraft.dao.ProductDAO;
import com.cartcraft.model.Product;
import com.cartcraft.model.User;
import com.cartcraft.session.SessionManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

/**
 * AdminDashboardFrame – dedicated window for ADMIN users.
 *
 * Tabs:
 *  1. Products  – View / Add / Edit / Delete + Low-Stock alerts
 *  2. Orders    – View all completed orders
 *  3. Analytics – Revenue charts and KPIs (AnalyticsPanel)
 */
public class AdminDashboardFrame extends JFrame {

    // ---- Products tab ----
    private JTable          productTable;
    private DefaultTableModel productModel;

    // ---- Orders tab ----
    private JTable          ordersTable;
    private DefaultTableModel ordersModel;

    // ---- DAOs ----
    private final ProductDAO productDAO = new ProductDAO();
    private final OrderDAO   orderDAO   = new OrderDAO();

    // ---- Low-stock threshold ----
    private static final int LOW_STOCK_THRESHOLD = 5;

    // Theme colours
    private static final Color C_HEADER_TOP  = new Color(63, 81, 181);
    private static final Color C_HEADER_BOT  = new Color(100, 81, 200);
    private static final Color C_ADD    = new Color(56, 142, 60);
    private static final Color C_EDIT   = new Color(33, 150, 243);
    private static final Color C_DELETE = new Color(211, 47, 47);
    private static final Color C_WARN   = new Color(255, 152, 0);

    public AdminDashboardFrame() {
        User admin = SessionManager.getInstance().getCurrentUser();
        setTitle("CartCraft – Admin Dashboard  |  " + (admin != null ? admin.getName() : "Admin"));
        setSize(1100, 720);
        setExtendedState(JFrame.MAXIMIZED_BOTH); // open maximized / full-screen
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);
        buildUI();
        setVisible(true);
    }

    // =====================================================================
    // TOP-LEVEL LAYOUT
    // =====================================================================
    private void buildUI() {
        JPanel root = gradientPanel();
        root.setLayout(new BorderLayout());
        setContentPane(root);

        // ---- Header ----
        root.add(buildHeader(), BorderLayout.NORTH);

        // ---- Tabbed pane ----
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tabs.setBorder(new EmptyBorder(10, 20, 20, 20));
        tabs.setOpaque(false);

        tabs.addTab("Products",   buildProductsTab());
        tabs.addTab("Orders",     buildOrdersTab());
        tabs.addTab("Analytics",  new AnalyticsPanel());

        root.add(tabs, BorderLayout.CENTER);
    }

    // =====================================================================
    // HEADER
    // =====================================================================
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(18, 30, 12, 30));

        JLabel title = new JLabel("CartCraft Admin");
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);

        User admin = SessionManager.getInstance().getCurrentUser();
        if (admin != null) {
            JLabel userLbl = new JLabel("Logged in as: " + admin.getName());
            userLbl.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            userLbl.setForeground(Color.WHITE);
            right.add(userLbl);
        }

        JButton logoutBtn = headerButton("Logout", new Color(244, 67, 54));
        logoutBtn.addActionListener(e -> logout());
        right.add(logoutBtn);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    // =====================================================================
    // PRODUCTS TAB
    // =====================================================================
    private JPanel buildProductsTab() {
        JPanel p = whiteCard();

        // ---- Table ----
        productModel = new DefaultTableModel(
                new String[]{"ID", "Name", "Price (Rs.)", "Stock", "Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        productTable = new JTable(productModel);
        productTable.setRowHeight(32);
        productTable.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        productTable.setSelectionBackground(new Color(232, 234, 246));
        productTable.setGridColor(new Color(240, 240, 240));
        productTable.setShowVerticalLines(false);
        styleHeader(productTable);

        // Colour stock column
        productTable.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                if (!sel) {
                    int stock = (v instanceof Number) ? ((Number) v).intValue() : -1;
                    c.setForeground(stock < LOW_STOCK_THRESHOLD ? new Color(211, 47, 47) : new Color(40, 40, 40));
                }
                setHorizontalAlignment(JLabel.CENTER);
                return c;
            }
        });
        productTable.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                if (!sel) {
                    boolean low = "! Low Stock".equals(v);
                    setForeground(low ? new Color(211, 47, 47) : new Color(56, 142, 60));
                    setFont(getFont().deriveFont(low ? Font.BOLD : Font.PLAIN));
                }
                setHorizontalAlignment(JLabel.CENTER);
                return this;
            }
        });

        JScrollPane scroll = new JScrollPane(productTable);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)));

        // ---- Button bar ----
        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnBar.setBackground(Color.WHITE);
        JButton addBtn     = actionButton("+ Add Product", C_ADD);
        JButton editBtn    = actionButton("/ Edit",        C_EDIT);
        JButton delBtn     = actionButton("X Delete",      C_DELETE);
        JButton alertBtn   = actionButton("! Low Stock",   C_WARN);
        JButton refreshBtn = actionButton("Refresh",       new Color(100, 100, 100));

        addBtn.addActionListener(e     -> showAddProductDialog());
        editBtn.addActionListener(e    -> showEditProductDialog());
        delBtn.addActionListener(e     -> deleteSelectedProduct());
        alertBtn.addActionListener(e   -> showLowStockDialog());
        refreshBtn.addActionListener(e -> loadProducts());

        btnBar.add(addBtn); btnBar.add(editBtn); btnBar.add(delBtn);
        btnBar.add(alertBtn); btnBar.add(refreshBtn);

        p.add(btnBar, BorderLayout.NORTH);
        p.add(scroll, BorderLayout.CENTER);

        loadProducts();
        return p;
    }

    private void loadProducts() {
        productModel.setRowCount(0);
        try {
            for (Product pr : productDAO.getAllProducts()) {
                String status = pr.getStock() < LOW_STOCK_THRESHOLD ? "! Low Stock" : "In Stock";
                productModel.addRow(new Object[]{
                        pr.getProductId(), pr.getName(),
                        pr.getPrice(), pr.getStock(), status
                });
            }
        } catch (Exception ex) { showError("Load products: " + ex.getMessage()); }
    }

    // ---- Add product dialog ----
    private void showAddProductDialog() {
        JTextField nameF  = new JTextField(18);
        JTextField priceF = new JTextField("0.00", 10);
        JTextField stockF = new JTextField("0", 10);

        JPanel form = formPanel(
                "Product Name:", nameF,
                "Price (Rs.):", priceF,
                "Stock:",        stockF
        );
        int result = JOptionPane.showConfirmDialog(this, form,
                "Add New Product", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;
        try {
            productDAO.addProduct(nameF.getText().trim(),
                    Double.parseDouble(priceF.getText().trim()),
                    Integer.parseInt(stockF.getText().trim()));
            loadProducts();
            JOptionPane.showMessageDialog(this, "Product added successfully!", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) { showError("Add product: " + e.getMessage()); }
    }

    // ---- Edit product dialog ----
    private void showEditProductDialog() {
        int row = productTable.getSelectedRow();
        if (row < 0) { showWarn("Please select a product to edit."); return; }

        int    id    = (int)    productModel.getValueAt(row, 0);
        String name  = (String) productModel.getValueAt(row, 1);
        double price = (double) productModel.getValueAt(row, 2);
        int    stock = (int)    productModel.getValueAt(row, 3);

        JTextField nameF  = new JTextField(name, 18);
        JTextField priceF = new JTextField(String.valueOf(price), 10);
        JTextField stockF = new JTextField(String.valueOf(stock), 10);

        JPanel form = formPanel(
                "Product Name:", nameF,
                "Price (Rs.):", priceF,
                "Stock:",        stockF
        );
        int result = JOptionPane.showConfirmDialog(this, form,
                "Edit Product #" + id, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;
        try {
            productDAO.updateProduct(id,
                    nameF.getText().trim(),
                    Double.parseDouble(priceF.getText().trim()),
                    Integer.parseInt(stockF.getText().trim()));
            loadProducts();
            JOptionPane.showMessageDialog(this, "Product updated.", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) { showError("Edit product: " + e.getMessage()); }
    }

    // ---- Delete product ----
    private void deleteSelectedProduct() {
        int row = productTable.getSelectedRow();
        if (row < 0) { showWarn("Please select a product to delete."); return; }
        int id    = (int)    productModel.getValueAt(row, 0);
        String nm = (String) productModel.getValueAt(row, 1);

        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete product \"" + nm + "\"? This cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            productDAO.deleteProduct(id);
            loadProducts();
        } catch (Exception e) {
            showError("Cannot delete: product may be referenced in past orders.\n" + e.getMessage());
        }
    }

    // ---- Low stock dialog ----
    private void showLowStockDialog() {
        try {
            List<Product> list = productDAO.getLowStockProducts(LOW_STOCK_THRESHOLD);
            if (list.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "All products are adequately stocked (stock >= " + LOW_STOCK_THRESHOLD + ").",
                        "Low Stock Alerts", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            DefaultTableModel m = new DefaultTableModel(
                    new String[]{"ID", "Product Name", "Stock"}, 0) {
                public boolean isCellEditable(int r, int c) { return false; }
            };
            for (Product p : list) m.addRow(new Object[]{p.getProductId(), p.getName(), p.getStock()});
            JTable t = new JTable(m);
            t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            t.setRowHeight(28);
            styleHeader(t);
            JScrollPane sp = new JScrollPane(t);
            sp.setPreferredSize(new Dimension(400, 200));
            JOptionPane.showMessageDialog(this, sp,
                    "! " + list.size() + " Low Stock Product(s)", JOptionPane.WARNING_MESSAGE);
        } catch (Exception e) { showError(e.getMessage()); }
    }

    // =====================================================================
    // ORDERS TAB
    // =====================================================================
    private JPanel buildOrdersTab() {
        JPanel p = whiteCard();

        ordersModel = new DefaultTableModel(
                new String[]{"Order #", "Customer", "Amount (Rs.)", "Payment", "Status",
                             "Invoice No", "Date"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        ordersTable = new JTable(ordersModel);
        ordersTable.setRowHeight(30);
        ordersTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        ordersTable.setSelectionBackground(new Color(232, 234, 246));
        ordersTable.setGridColor(new Color(240, 240, 240));
        ordersTable.setShowVerticalLines(false);
        styleHeader(ordersTable);

        JScrollPane scroll = new JScrollPane(ordersTable);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)));

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnBar.setBackground(Color.WHITE);
        JButton refreshBtn = actionButton("Refresh", new Color(100, 100, 100));
        refreshBtn.addActionListener(e -> loadOrders());
        btnBar.add(refreshBtn);

        p.add(btnBar, BorderLayout.NORTH);
        p.add(scroll, BorderLayout.CENTER);

        loadOrders();
        return p;
    }

    private void loadOrders() {
        ordersModel.setRowCount(0);
        try {
            for (Object[] row : orderDAO.getAllOrderRows()) {
                ordersModel.addRow(row);
            }
        } catch (Exception ex) { showError("Load orders: " + ex.getMessage()); }
    }

    // =====================================================================
    // LOGOUT
    // =====================================================================
    private void logout() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Logout and return to the Login screen?",
                "Logout", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        SessionManager.getInstance().logout();
        dispose();
        new LoginFrame();
    }

    // =====================================================================
    // UI HELPERS
    // =====================================================================

    private JPanel gradientPanel() {
        return new JPanel() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                GradientPaint gp = new GradientPaint(0, 0, C_HEADER_TOP, getWidth(), getHeight(), C_HEADER_BOT);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
    }

    private JPanel whiteCard() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(14, 14, 14, 14));
        return p;
    }

    private void styleHeader(JTable table) {
        JTableHeader h = table.getTableHeader();
        h.setFont(new Font("Segoe UI", Font.BOLD, 13));
        h.setPreferredSize(new Dimension(h.getWidth(), 36));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean s, boolean f, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, v, s, f, r, c);
                lbl.setBackground(C_HEADER_TOP);
                lbl.setForeground(Color.WHITE);
                lbl.setHorizontalAlignment(JLabel.CENTER);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
                lbl.setOpaque(true);
                return lbl;
            }
        });
    }

    private JButton actionButton(String label, Color bg) {
        JButton btn = new JButton(label);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(Color.WHITE);
        btn.setBackground(bg);
        btn.setOpaque(true); btn.setContentAreaFilled(true);
        btn.setBorderPainted(false); btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(bg.darker()); }
            public void mouseExited(MouseEvent e)  { btn.setBackground(bg); }
        });
        return btn;
    }

    private JButton headerButton(String label, Color bg) {
        JButton btn = actionButton(label, bg);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        return btn;
    }

    /** Build a simple 2-column label/field form panel for JOptionPane use. */
    private JPanel formPanel(String l1, JComponent f1,
                              String l2, JComponent f2,
                              String l3, JComponent f3) {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        for (Object[] pair : new Object[][]{{l1, f1},{l2, f2},{l3, f3}}) {
            gbc.gridx = 0; gbc.gridy = row; gbc.fill = GridBagConstraints.NONE;
            p.add(new JLabel((String) pair[0]), gbc);
            gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
            p.add((JComponent) pair[1], gbc);
            gbc.weightx = 0; row++;
        }
        return p;
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void showWarn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Warning", JOptionPane.WARNING_MESSAGE);
    }
}
