package com.cartcraft.ui;

import com.cartcraft.dao.UserDAO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;

/**
 * RegisterFrame – modal dialog for creating a new user account.
 *
 * Opens from LoginFrame via the "Register" link.
 * Collects name, email, password, confirm-password, and role (CUSTOMER / ADMIN).
 * Validates input client-side, then delegates to UserDAO.register().
 */
public class RegisterFrame extends JDialog {

    private JTextField     nameField;
    private JTextField     emailField;
    private JPasswordField passField;
    private JPasswordField confirmPassField;
    private JComboBox<String> roleCombo;
    private JLabel         msgLabel;

    public RegisterFrame(Frame parent) {
        super(parent, "CartCraft – Register", true);
        setSize(420, 540);
        setLocationRelativeTo(parent);
        setResizable(false);
        buildUI();
        setVisible(true);
    }

    private void buildUI() {
        JPanel bg = LoginFrame.gradientPanel();
        bg.setLayout(new GridBagLayout());
        setContentPane(bg);

        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(30, 40, 30, 40));
        card.setPreferredSize(new Dimension(320, 470));

        JLabel title = new JLabel("Create Account");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(LoginFrame.COLOR_BTN);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel nameLbl   = LoginFrame.fieldLabel("Full Name");
        nameField = LoginFrame.styledTextField("John Doe");

        JLabel emailLbl  = LoginFrame.fieldLabel("Email");
        emailField = LoginFrame.styledTextField("you@example.com");

        JLabel passLbl   = LoginFrame.fieldLabel("Password (min 6 chars)");
        passField = new JPasswordField();
        LoginFrame.styleField(passField, "");

        JLabel confirmLbl = LoginFrame.fieldLabel("Confirm Password");
        confirmPassField = new JPasswordField();
        LoginFrame.styleField(confirmPassField, "");

        JLabel roleLbl = LoginFrame.fieldLabel("Role");
        roleCombo = new JComboBox<>(new String[]{"CUSTOMER", "ADMIN"});
        roleCombo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        roleCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        roleCombo.setAlignmentX(Component.LEFT_ALIGNMENT);

        msgLabel = new JLabel(" ");
        msgLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        msgLabel.setForeground(new Color(211, 47, 47));
        msgLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton registerBtn = new JButton("Register");
        LoginFrame.styleButton(registerBtn);
        registerBtn.addActionListener(e -> doRegister());

        JLabel cancel = new JLabel("<html><u>Back to Login</u></html>");
        cancel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cancel.setForeground(LoginFrame.COLOR_BTN);
        cancel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cancel.setAlignmentX(Component.CENTER_ALIGNMENT);
        cancel.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { dispose(); }
        });

        card.add(title);
        card.add(Box.createRigidArea(new Dimension(0, 22)));
        card.add(nameLbl);       card.add(Box.createRigidArea(new Dimension(0, 5)));
        card.add(nameField);     card.add(Box.createRigidArea(new Dimension(0, 12)));
        card.add(emailLbl);      card.add(Box.createRigidArea(new Dimension(0, 5)));
        card.add(emailField);    card.add(Box.createRigidArea(new Dimension(0, 12)));
        card.add(passLbl);       card.add(Box.createRigidArea(new Dimension(0, 5)));
        card.add(passField);     card.add(Box.createRigidArea(new Dimension(0, 12)));
        card.add(confirmLbl);    card.add(Box.createRigidArea(new Dimension(0, 5)));
        card.add(confirmPassField); card.add(Box.createRigidArea(new Dimension(0, 12)));
        card.add(roleLbl);       card.add(Box.createRigidArea(new Dimension(0, 5)));
        card.add(roleCombo);     card.add(Box.createRigidArea(new Dimension(0, 8)));
        card.add(msgLabel);      card.add(Box.createRigidArea(new Dimension(0, 10)));
        card.add(registerBtn);   card.add(Box.createRigidArea(new Dimension(0, 14)));
        card.add(cancel);

        bg.add(card);
    }

    private void doRegister() {
        String name        = nameField.getText().trim();
        String email       = emailField.getText().trim();
        String pass        = new String(passField.getPassword());
        String confirmPass = new String(confirmPassField.getPassword());
        String role        = (String) roleCombo.getSelectedItem();

        if (name.isEmpty() || email.isEmpty() || pass.isEmpty()) {
            msgLabel.setText("All fields are required.");
            return;
        }
        if (!pass.equals(confirmPass)) {
            msgLabel.setText("Passwords do not match.");
            return;
        }
        if (pass.length() < 6) {
            msgLabel.setText("Password must be at least 6 characters.");
            return;
        }

        new Thread(() -> {
            try {
                UserDAO dao = new UserDAO();
                if (dao.emailExists(email)) {
                    SwingUtilities.invokeLater(() -> msgLabel.setText("Email already registered."));
                    return;
                }
                dao.register(name, email, pass, role);
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this,
                            "Account created successfully!\nYou can now log in.",
                            "Registered",
                            JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> msgLabel.setText("Error: " + ex.getMessage()));
            }
        }).start();
    }
}
