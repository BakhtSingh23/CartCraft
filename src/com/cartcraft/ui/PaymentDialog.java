package com.cartcraft.ui;

import com.cartcraft.dao.OrderDAO;
import com.cartcraft.model.User;
import com.cartcraft.session.SessionManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.Random;

/**
 * PaymentDialog – multi-step modal dialog for checkout.
 *
 * Step 1 : Choose payment method (UPI / Card / COD)
 * Step 2 : Enter payment details for the chosen method
 * Step 3 : Animated "processing" screen (2-3 s simulation)
 * Step 4a: Success – show invoice number, save order
 * Step 4b: Failure – show retry option
 */
public class PaymentDialog extends JDialog {

    // ---- Input from caller ----
    private final double subtotal;
    private final double discount;
    private final double finalAmount;

    // ---- Internal state ----
    private String  selectedMethod   = "UPI";
    private boolean orderSaved       = false;
    private String  generatedInvoice = "";

    // ---- Card layout steps ----
    private JPanel  stepContainer;
    private CardLayout stepLayout;

    private static final String STEP_METHOD  = "METHOD";
    private static final String STEP_DETAILS = "DETAILS";
    private static final String STEP_LOADING = "LOADING";
    private static final String STEP_SUCCESS = "SUCCESS";
    private static final String STEP_FAILURE = "FAILURE";

    // Detail fields (reused for both UPI & Card)
    private JTextField  upiIdField;
    private JTextField  cardNoField;
    private JTextField  cardNameField;
    private JTextField  cardExpiryField;
    private JTextField  cardCvvField;
    private JPanel      detailsPanel;    // holds dynamic details fields
    private CardLayout  detailsLayout;

    // Loading bar
    private JProgressBar progressBar;

    // Colours (mirrors CartCraft theme)
    private static final Color C_PRIMARY = new Color(63, 81, 181);
    private static final Color C_GREEN   = new Color(56, 142, 60);
    private static final Color C_RED     = new Color(211, 47, 47);

    /**
     * @param parent      owner frame (CartCraftGUI)
     * @param subtotal    pre-discount total
     * @param discount    discount amount
     * @param finalAmount amount to charge
     */
    public PaymentDialog(Frame parent, double subtotal, double discount, double finalAmount) {
        super(parent, "Checkout – Payment", true);
        this.subtotal    = subtotal;
        this.discount    = discount;
        this.finalAmount = finalAmount;
        setSize(480, 500);
        setLocationRelativeTo(parent);
        setResizable(false);
        buildUI();
        setVisible(true);
    }

    /** Returns true if the order was successfully saved (payment succeeded). */
    public boolean isOrderSaved() { return orderSaved; }

    /** Returns the generated invoice number (empty string if not saved). */
    public String getInvoiceNo() { return generatedInvoice; }

    // =====================================================================
    // UI CONSTRUCTION
    // =====================================================================

    private void buildUI() {
        stepLayout    = new CardLayout();
        stepContainer = new JPanel(stepLayout);
        stepContainer.setBackground(Color.WHITE);

        stepContainer.add(buildMethodStep(),  STEP_METHOD);
        stepContainer.add(buildDetailsStep(),  STEP_DETAILS);
        stepContainer.add(buildLoadingStep(),  STEP_LOADING);
        stepContainer.add(buildSuccessStep(),  STEP_SUCCESS);
        stepContainer.add(buildFailureStep(),  STEP_FAILURE);

        setContentPane(stepContainer);
        stepLayout.show(stepContainer, STEP_METHOD);
    }

    // ---- Step 1: Payment method selection ----
    private JPanel buildMethodStep() {
        JPanel p = whiteCard();

        JLabel title = heading("Choose Payment Method");
        JLabel amtLbl = subLabel(String.format("Amount to pay: Rs.%.2f", finalAmount));

        // Method buttons
        JToggleButton upiBtn  = methodButton("[UPI]  UPI Payment",          "UPI");
        JToggleButton cardBtn = methodButton("[Card]  Credit / Debit Card", "CARD");
        JToggleButton codBtn  = methodButton("[COD]  Cash on Delivery",     "COD");

        ButtonGroup bg = new ButtonGroup();
        bg.add(upiBtn); bg.add(cardBtn); bg.add(codBtn);
        upiBtn.setSelected(true);

        upiBtn.addActionListener(e  -> selectedMethod = "UPI");
        cardBtn.addActionListener(e -> selectedMethod = "CARD");
        codBtn.addActionListener(e  -> selectedMethod = "COD");

        JButton next = primaryButton("Continue ->");
        next.addActionListener(e -> {
            refreshDetailsStep();
            stepLayout.show(stepContainer, STEP_DETAILS);
        });

        p.add(title);
        p.add(Box.createRigidArea(new Dimension(0, 6)));
        p.add(amtLbl);
        p.add(Box.createRigidArea(new Dimension(0, 30)));
        p.add(upiBtn);
        p.add(Box.createRigidArea(new Dimension(0, 12)));
        p.add(cardBtn);
        p.add(Box.createRigidArea(new Dimension(0, 12)));
        p.add(codBtn);
        p.add(Box.createRigidArea(new Dimension(0, 30)));
        p.add(next);
        return p;
    }

    // ---- Step 2: Payment details ----
    private JPanel buildDetailsStep() {
        JPanel p = whiteCard();

        JLabel title = heading("Payment Details");

        // Inner card layout to swap UPI / Card / COD input
        detailsLayout = new CardLayout();
        detailsPanel  = new JPanel(detailsLayout);
        detailsPanel.setBackground(Color.WHITE);
        detailsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));

        // UPI
        JPanel upiPane = new JPanel();
        upiPane.setBackground(Color.WHITE);
        upiPane.setLayout(new BoxLayout(upiPane, BoxLayout.Y_AXIS));
        upiPane.add(LoginFrame.fieldLabel("UPI ID"));
        upiPane.add(Box.createRigidArea(new Dimension(0, 6)));
        upiIdField = LoginFrame.styledTextField("yourname@upi");
        upiPane.add(upiIdField);

        // Card
        JPanel cardPane = new JPanel();
        cardPane.setBackground(Color.WHITE);
        cardPane.setLayout(new BoxLayout(cardPane, BoxLayout.Y_AXIS));
        cardNoField     = LoginFrame.styledTextField("1234 5678 9012 3456");
        cardNameField   = LoginFrame.styledTextField("Cardholder Name");
        cardExpiryField = LoginFrame.styledTextField("MM/YY");
        cardCvvField    = LoginFrame.styledTextField("CVV");
        cardPane.add(LoginFrame.fieldLabel("Card Number"));
        cardPane.add(Box.createRigidArea(new Dimension(0, 5)));
        cardPane.add(cardNoField);
        cardPane.add(Box.createRigidArea(new Dimension(0, 8)));
        cardPane.add(LoginFrame.fieldLabel("Cardholder Name"));
        cardPane.add(Box.createRigidArea(new Dimension(0, 5)));
        cardPane.add(cardNameField);
        JPanel expCvvRow = new JPanel(new GridLayout(1, 2, 10, 0));
        expCvvRow.setBackground(Color.WHITE);
        expCvvRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        expCvvRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        expCvvRow.add(cardExpiryField);
        expCvvRow.add(cardCvvField);
        cardPane.add(Box.createRigidArea(new Dimension(0, 8)));
        cardPane.add(expCvvRow);

        // COD
        JPanel codPane = new JPanel();
        codPane.setBackground(Color.WHITE);
        codPane.setLayout(new BoxLayout(codPane, BoxLayout.Y_AXIS));
        JLabel codInfo = new JLabel("<html><p style='width:300px'>Pay in cash when your order arrives. "
                + "Make sure to keep the exact amount ready.</p></html>");
        codInfo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        codInfo.setForeground(new Color(80, 80, 80));
        codPane.add(codInfo);

        detailsPanel.add(upiPane,  "UPI");
        detailsPanel.add(cardPane, "CARD");
        detailsPanel.add(codPane,  "COD");
        detailsLayout.show(detailsPanel, "UPI");

        // Summary row
        JLabel summary = subLabel(String.format("Rs.%.2f  |  Discount: Rs.%.2f  |  Total: Rs.%.2f",
                subtotal, discount, finalAmount));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setBackground(Color.WHITE);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton back = outlineButton("<- Back");
        back.addActionListener(e -> stepLayout.show(stepContainer, STEP_METHOD));
        JButton pay = primaryButton("Pay Now");
        pay.addActionListener(e -> startPaymentSimulation());
        btnRow.add(back);
        btnRow.add(pay);

        p.add(title);
        p.add(Box.createRigidArea(new Dimension(0, 8)));
        p.add(summary);
        p.add(Box.createRigidArea(new Dimension(0, 22)));
        p.add(detailsPanel);
        p.add(Box.createRigidArea(new Dimension(0, 22)));
        p.add(btnRow);
        return p;
    }

    private void refreshDetailsStep() {
        detailsLayout.show(detailsPanel, selectedMethod);
    }

    // ---- Step 3: Loading / processing ----
    private JPanel buildLoadingStep() {
        JPanel p = whiteCard();
        p.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel icon = new JLabel("...");
        icon.setFont(new Font("Segoe UI", Font.BOLD, 48));
        icon.setForeground(new Color(63, 81, 181));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel msg = new JLabel("Processing your payment...");
        msg.setFont(new Font("Segoe UI", Font.BOLD, 18));
        msg.setForeground(C_PRIMARY);
        msg.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub = new JLabel("Please do not close this window.");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(Color.GRAY);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(false);
        progressBar.setForeground(C_PRIMARY);
        progressBar.setBackground(new Color(220, 220, 220));
        progressBar.setPreferredSize(new Dimension(300, 14));
        progressBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 14));
        progressBar.setAlignmentX(Component.CENTER_ALIGNMENT);

        p.add(Box.createVerticalGlue());
        p.add(icon);
        p.add(Box.createRigidArea(new Dimension(0, 20)));
        p.add(msg);
        p.add(Box.createRigidArea(new Dimension(0, 8)));
        p.add(sub);
        p.add(Box.createRigidArea(new Dimension(0, 30)));
        p.add(progressBar);
        p.add(Box.createVerticalGlue());
        return p;
    }

    // ---- Step 4a: Success ----
    private JPanel buildSuccessStep() {
        JPanel p = whiteCard();

        JLabel icon = new JLabel("OK");
        icon.setFont(new Font("Segoe UI", Font.BOLD, 48));
        icon.setForeground(C_GREEN);
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Payment Successful!");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(C_GREEN);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel invLabel = new JLabel(); // populated dynamically
        invLabel.setName("invLabel");
        invLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        invLabel.setForeground(new Color(60, 60, 60));
        invLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel amtLabel = new JLabel(String.format("Amount paid: Rs.%.2f", finalAmount));
        amtLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        amtLabel.setForeground(C_PRIMARY);
        amtLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton close = primaryButton("Done");
        close.setBackground(C_GREEN);
        close.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { close.setBackground(C_GREEN.darker()); }
            public void mouseExited(MouseEvent e)  { close.setBackground(C_GREEN); }
        });
        close.addActionListener(e -> dispose());

        p.add(Box.createVerticalGlue());
        p.add(icon);
        p.add(Box.createRigidArea(new Dimension(0, 16)));
        p.add(title);
        p.add(Box.createRigidArea(new Dimension(0, 10)));
        p.add(invLabel);
        p.add(Box.createRigidArea(new Dimension(0, 8)));
        p.add(amtLabel);
        p.add(Box.createRigidArea(new Dimension(0, 30)));
        p.add(close);
        p.add(Box.createVerticalGlue());
        return p;
    }

    // ---- Step 4b: Failure ----
    private JPanel buildFailureStep() {
        JPanel p = whiteCard();

        JLabel icon = new JLabel("FAIL");
        icon.setFont(new Font("Segoe UI", Font.BOLD, 36));
        icon.setForeground(C_RED);
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Payment Failed");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(C_RED);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel reason = new JLabel("Transaction could not be processed. Please try again.");
        reason.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        reason.setForeground(new Color(80, 80, 80));
        reason.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        btnRow.setBackground(Color.WHITE);
        btnRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton retry = primaryButton("Retry");
        retry.addActionListener(e -> stepLayout.show(stepContainer, STEP_METHOD));

        JButton cancel = outlineButton("Cancel");
        cancel.addActionListener(e -> dispose());

        btnRow.add(retry);
        btnRow.add(cancel);

        p.add(Box.createVerticalGlue());
        p.add(icon);
        p.add(Box.createRigidArea(new Dimension(0, 16)));
        p.add(title);
        p.add(Box.createRigidArea(new Dimension(0, 10)));
        p.add(reason);
        p.add(Box.createRigidArea(new Dimension(0, 30)));
        p.add(btnRow);
        p.add(Box.createVerticalGlue());
        return p;
    }

    // =====================================================================
    // PAYMENT SIMULATION
    // =====================================================================

    private void startPaymentSimulation() {
        // Validate details
        if (!validateDetails()) return;

        stepLayout.show(stepContainer, STEP_LOADING);
        progressBar.setValue(0);

        // Simulate a 2-3 second payment process using a Timer
        int totalMs  = 2000 + new Random().nextInt(1000); // 2000-3000 ms
        int tickMs   = 50;
        int[] elapsed = {0};

        Timer timer = new Timer(tickMs, null);
        timer.addActionListener(e -> {
            elapsed[0] += tickMs;
            int pct = Math.min(100, elapsed[0] * 100 / totalMs);
            progressBar.setValue(pct);

            if (elapsed[0] >= totalMs) {
                timer.stop();
                // 80% success rate simulation
                boolean success = new Random().nextInt(10) < 8;
                if (success) {
                    onPaymentSuccess();
                } else {
                    stepLayout.show(stepContainer, STEP_FAILURE);
                }
            }
        });
        timer.start();
    }

    private boolean validateDetails() {
        switch (selectedMethod) {
            case "UPI":
                if (upiIdField.getText().trim().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter your UPI ID.", "UPI ID Required",
                            JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                break;
            case "CARD":
                if (cardNoField.getText().trim().isEmpty() ||
                    cardNameField.getText().trim().isEmpty() ||
                    cardExpiryField.getText().trim().isEmpty() ||
                    cardCvvField.getText().trim().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please fill in all card details.", "Card Details Required",
                            JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                break;
            // COD: no details needed
        }
        return true;
    }

    private void onPaymentSuccess() {
        // Generate invoice number: INV-<timestamp>
        generatedInvoice = "INV-" + System.currentTimeMillis();

        // Save order in background
        new Thread(() -> {
            try {
                User user = SessionManager.getInstance().getCurrentUser();
                int userId = (user != null) ? user.getId() : 0;

                OrderDAO dao = new OrderDAO();
                dao.saveOrder(userId, subtotal, discount, finalAmount, selectedMethod, generatedInvoice);
                orderSaved = true;

                // Update the invoice label inside the success step
                SwingUtilities.invokeLater(() -> {
                    updateSuccessInvoiceLabel();
                    stepLayout.show(stepContainer, STEP_SUCCESS);
                });

            } catch (Exception ex) {
                ex.printStackTrace();
                SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(this,
                        "Order could not be saved: " + ex.getMessage(),
                        "DB Error", JOptionPane.ERROR_MESSAGE)
                );
            }
        }).start();
    }

    private void updateSuccessInvoiceLabel() {
        // Walk the step container to find the JLabel named "invLabel"
        for (Component comp : stepContainer.getComponents()) {
            if (comp instanceof JPanel) {
                setInvoiceLabelText((JPanel) comp);
            }
        }
    }

    private void setInvoiceLabelText(JPanel panel) {
        for (Component c : panel.getComponents()) {
            if (c instanceof JLabel && "invLabel".equals(((JLabel) c).getName())) {
                ((JLabel) c).setText("Invoice No: " + generatedInvoice);
                return;
            }
            if (c instanceof JPanel) setInvoiceLabelText((JPanel) c);
        }
    }

    // =====================================================================
    // UI helper factory methods
    // =====================================================================

    private JPanel whiteCard() {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(40, 50, 40, 50));
        return p;
    }

    private JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 20));
        l.setForeground(C_PRIMARY);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    private JLabel subLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        l.setForeground(Color.GRAY);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    // Method button labels use plain text to ensure cross-platform rendering
    private JToggleButton methodButton(String label, String method) {
        JToggleButton btn = new JToggleButton(label);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(190, 190, 190)),
                new EmptyBorder(8, 20, 8, 20)
        ));
        btn.addItemListener(e -> {
            if (btn.isSelected()) {
                btn.setBackground(new Color(232, 234, 246));
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(C_PRIMARY, 2),
                        new EmptyBorder(8, 20, 8, 20)));
            } else {
                btn.setBackground(UIManager.getColor("Button.background"));
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(190, 190, 190)),
                        new EmptyBorder(8, 20, 8, 20)));
            }
        });
        return btn;
    }

    private JButton primaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setForeground(Color.WHITE);
        btn.setBackground(C_PRIMARY);
        btn.setOpaque(true); btn.setContentAreaFilled(true);
        btn.setBorderPainted(false); btn.setFocusPainted(false);
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(C_PRIMARY.darker()); }
            public void mouseExited(MouseEvent e)  { btn.setBackground(C_PRIMARY); }
        });
        return btn;
    }

    private JButton outlineButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        btn.setForeground(C_PRIMARY);
        btn.setBackground(Color.WHITE);
        btn.setOpaque(true); btn.setContentAreaFilled(true);
        btn.setBorderPainted(true); btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createLineBorder(C_PRIMARY, 1));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }
}
