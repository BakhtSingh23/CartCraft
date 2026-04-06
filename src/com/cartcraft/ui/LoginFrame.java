package com.cartcraft.ui;

import com.cartcraft.dao.UserDAO;
import com.cartcraft.model.User;
import com.cartcraft.session.SessionManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;

/**
 * LoginFrame – entry-point window for CartCraft (GUI mode).
 *
 * Authenticates the user via UserDAO and redirects to:
 *   - AdminDashboardFrame  for ADMIN role
 *   - CartCraftGUI         for CUSTOMER role
 *
 * Also provides static UI-helper methods (fieldLabel, styledTextField, etc.)
 * used by RegisterFrame and PaymentDialog.
 */
public class LoginFrame extends JFrame {

    private JTextField     emailField;
    private JPasswordField passwordField;
    private JButton        loginBtn;
    private JLabel         msgLabel;

    // Shared theme colours
    static final Color COLOR_TOP    = new Color(100, 181, 246);
    static final Color COLOR_BOTTOM = new Color(171, 146, 255);
    static final Color COLOR_BTN    = new Color(63, 81, 181);
    static final Color COLOR_LINK   = new Color(255, 255, 255);

    public LoginFrame() {
        setTitle("CartCraft – Login");
        setSize(440, 560);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        buildUI();
        setVisible(true);
    }

    private void buildUI() {
        JPanel bg = gradientPanel();
        bg.setLayout(new GridBagLayout());
        setContentPane(bg);

        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(35, 40, 35, 40));
        card.setPreferredSize(new Dimension(320, 430));

        JLabel logo = new JLabel("CartCraft");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 30));
        logo.setForeground(COLOR_BTN);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub = new JLabel("Sign in to continue");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(Color.GRAY);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel emailLbl = fieldLabel("Email");
        emailLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        emailField = styledTextField("you@example.com");
        emailField.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel passLbl = fieldLabel("Password");
        passLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        passwordField = new JPasswordField();
        styleField(passwordField, "");
        passwordField.setAlignmentX(Component.CENTER_ALIGNMENT);

        msgLabel = new JLabel(" ");
        msgLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        msgLabel.setForeground(new Color(211, 47, 47));
        msgLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        loginBtn = new JButton("Login");
        styleButton(loginBtn);
        loginBtn.addActionListener(e -> doLogin());

        JLabel register = new JLabel("<html><u>Don't have an account? Register</u></html>");
        register.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        register.setForeground(COLOR_BTN);
        register.setCursor(new Cursor(Cursor.HAND_CURSOR));
        register.setAlignmentX(Component.CENTER_ALIGNMENT);
        register.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { openRegister(); }
        });

        passwordField.addActionListener(e -> doLogin());

        card.add(logo);
        card.add(Box.createRigidArea(new Dimension(0, 4)));
        card.add(sub);
        card.add(Box.createRigidArea(new Dimension(0, 28)));
        card.add(emailLbl);   card.add(Box.createRigidArea(new Dimension(0, 6)));
        card.add(emailField); card.add(Box.createRigidArea(new Dimension(0, 16)));
        card.add(passLbl);    card.add(Box.createRigidArea(new Dimension(0, 6)));
        card.add(passwordField); card.add(Box.createRigidArea(new Dimension(0, 6)));
        card.add(msgLabel);   card.add(Box.createRigidArea(new Dimension(0, 18)));
        card.add(loginBtn);   card.add(Box.createRigidArea(new Dimension(0, 20)));
        card.add(register);

        bg.add(card);
    }

    private void doLogin() {
        String email    = emailField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (email.isEmpty() || password.isEmpty()) {
            msgLabel.setText("Please fill in all fields.");
            return;
        }

        loginBtn.setEnabled(false);
        loginBtn.setText("Signing in...");

        new Thread(() -> {
            try {
                UserDAO dao = new UserDAO();
                User user = dao.login(email, password);
                SwingUtilities.invokeLater(() -> {
                    if (user == null) {
                        msgLabel.setText("Invalid email or password.");
                        loginBtn.setEnabled(true);
                        loginBtn.setText("Login");
                    } else {
                        SessionManager.getInstance().login(user);
                        dispose();
                        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
                            new AdminDashboardFrame();
                        } else {
                            new CartCraftGUI();
                        }
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    msgLabel.setText("Login failed: " + ex.getMessage());
                    loginBtn.setEnabled(true);
                    loginBtn.setText("Login");
                });
            }
        }).start();
    }

    private void openRegister() {
        new RegisterFrame(this);
    }

    // ---- Shared UI helpers (used by other frames) ----

    static JPanel gradientPanel() {
        return new JPanel() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                GradientPaint gp = new GradientPaint(0, 0, COLOR_TOP, 0, getHeight(), COLOR_BOTTOM);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
    }

    public static JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(new Color(55, 55, 55));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    public static JTextField styledTextField(String placeholder) {
        JTextField tf = new JTextField();
        styleField(tf, placeholder);
        return tf;
    }

    public static void styleField(JTextField tf, String placeholder) {
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        tf.setAlignmentX(Component.LEFT_ALIGNMENT);
        tf.putClientProperty("JTextField.placeholderText", placeholder);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                new EmptyBorder(6, 10, 6, 10)
        ));
    }

    static void styleButton(JButton btn) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        btn.setForeground(Color.WHITE);
        btn.setBackground(COLOR_BTN);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(COLOR_BTN.darker()); }
            public void mouseExited(MouseEvent e)  { btn.setBackground(COLOR_BTN); }
        });
    }
}
