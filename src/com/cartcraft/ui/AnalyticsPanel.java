package com.cartcraft.ui;

import com.cartcraft.dao.OrderDAO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Map;

/**
 * AnalyticsPanel – Admin analytics view rendered with pure Java2D (no external library).
 *
 * Shows:
 *   - Key metric cards  – Total Revenue, Total Orders, Most Sold Product
 *   - Monthly Sales bar chart  (last 12 months from the orders table)
 *   - Product-wise sales pie chart (top products by quantity sold)
 *
 * Data is fetched live from MySQL via OrderDAO.
 */
public class AnalyticsPanel extends JPanel {

    private static final Color C_PRIMARY = new Color(63, 81, 181);
    private static final Color C_GREEN   = new Color(56, 142, 60);
    private static final Color C_ACCENT  = new Color(255, 152, 0);

    // Data holders (populated on refresh)
    private double              totalRevenue;
    private int                 totalOrders;
    private String              mostSold;
    private Map<String, Double> monthlyRevenue;
    private Map<String, Integer>productSales;

    public AnalyticsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(20, 20, 20, 20));
        setBackground(new Color(245, 245, 250));
        loadData();
        buildUI();
    }

    /** Reload data from DB and rebuild the UI. */
    public void refresh() {
        removeAll();
        loadData();
        buildUI();
        revalidate();
        repaint();
    }

    // =====================================================================
    // Data loading
    // =====================================================================
    private void loadData() {
        try {
            OrderDAO dao = new OrderDAO();
            totalRevenue   = dao.getTotalRevenue();
            totalOrders    = dao.getTotalOrderCount();
            mostSold       = dao.getMostSoldProduct();
            monthlyRevenue = dao.getMonthlyRevenue();
            productSales   = dao.getProductSales();
        } catch (Exception e) {
            totalRevenue = 0; totalOrders = 0; mostSold = "N/A";
            monthlyRevenue = new java.util.LinkedHashMap<>();
            productSales   = new java.util.LinkedHashMap<>();
        }
    }

    // =====================================================================
    // UI Construction
    // =====================================================================
    private void buildUI() {
        // Top KPI cards row
        JPanel kpiRow = new JPanel(new GridLayout(1, 3, 15, 0));
        kpiRow.setOpaque(false);
        kpiRow.add(kpiCard("Total Revenue",  String.format("Rs.%.2f", totalRevenue), C_PRIMARY));
        kpiRow.add(kpiCard("Total Orders",   String.valueOf(totalOrders),             C_GREEN));
        kpiRow.add(kpiCard("Most Sold",      mostSold,                                C_ACCENT));
        add(kpiRow, BorderLayout.NORTH);

        // Chart row
        JPanel chartRow = new JPanel(new GridLayout(1, 2, 15, 0));
        chartRow.setOpaque(false);
        chartRow.add(wrapInCard("Monthly Revenue (Rs.)", buildBarChart()));
        chartRow.add(wrapInCard("Product Sales (Qty)", buildPieChart()));
        add(chartRow, BorderLayout.CENTER);

        // Refresh button at bottom
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.setOpaque(false);
        JButton btn = new JButton("Refresh Data");
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(Color.WHITE);
        btn.setBackground(C_PRIMARY);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> refresh());
        south.add(btn);
        add(south, BorderLayout.SOUTH);
    }

    // ---- KPI card widget ----
    private JPanel kpiCard(String label, String value, Color accent) {
        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent, 2, true),
                new EmptyBorder(18, 22, 18, 22)));

        JLabel vLbl = new JLabel(value);
        vLbl.setFont(new Font("Segoe UI", Font.BOLD, 22));
        vLbl.setForeground(accent);
        vLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel nLbl = new JLabel(label);
        nLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        nLbl.setForeground(Color.GRAY);
        nLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(vLbl);
        card.add(Box.createRigidArea(new Dimension(0, 6)));
        card.add(nLbl);
        return card;
    }

    // ---- Wrap a chart panel inside a white card with title ----
    private JPanel wrapInCard(String title, JPanel chart) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 220, 220), 1, true),
                new EmptyBorder(14, 14, 14, 14)));

        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 14));
        t.setForeground(new Color(50, 50, 50));
        card.add(t, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    // =====================================================================
    // Bar Chart – Monthly Revenue
    // =====================================================================
    private JPanel buildBarChart() {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setBackground(Color.WHITE);
                g2.clearRect(0, 0, getWidth(), getHeight());

                if (monthlyRevenue.isEmpty()) {
                    drawNoData(g2);
                    return;
                }

                int pad   = 50;
                int w     = getWidth()  - pad * 2;
                int h     = getHeight() - pad * 2;
                int n     = monthlyRevenue.size();
                int bw    = Math.max(10, w / n - 8); // bar width

                double maxVal = monthlyRevenue.values().stream()
                        .mapToDouble(Double::doubleValue).max().orElse(1);

                // Draw grid lines
                g2.setColor(new Color(230, 230, 230));
                g2.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL,
                        0, new float[]{4}, 0));
                for (int i = 0; i <= 4; i++) {
                    int y = pad + (int) (h * (1.0 - i / 4.0));
                    g2.drawLine(pad, y, pad + w, y);
                    g2.setColor(new Color(160, 160, 160));
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                    g2.drawString(String.format("Rs.%.0f", maxVal * i / 4), 2, y + 4);
                    g2.setColor(new Color(230, 230, 230));
                }
                g2.setStroke(new BasicStroke(1));

                // Draw bars
                int idx = 0;
                for (Map.Entry<String, Double> entry : monthlyRevenue.entrySet()) {
                    double val   = entry.getValue();
                    int    barH  = (int) (h * val / maxVal);
                    int    x     = pad + idx * (w / n) + (w / n - bw) / 2;
                    int    y     = pad + h - barH;

                    // Bar fill with gradient
                    GradientPaint gp = new GradientPaint(x, y, C_PRIMARY, x, y + barH, C_PRIMARY.brighter());
                    g2.setPaint(gp);
                    g2.fillRoundRect(x, y, bw, barH, 6, 6);

                    // Month label
                    g2.setColor(new Color(90, 90, 90));
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                    String month = entry.getKey().length() > 7 ? entry.getKey().substring(5) : entry.getKey();
                    g2.drawString(month, x, pad + h + 14);
                    idx++;
                }
            }

            { setBackground(Color.WHITE); setPreferredSize(new Dimension(0, 220)); }
        };
    }

    // =====================================================================
    // Pie Chart – Product Sales
    // =====================================================================
    private JPanel buildPieChart() {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setBackground(Color.WHITE);
                g2.clearRect(0, 0, getWidth(), getHeight());

                if (productSales.isEmpty()) {
                    drawNoData(g2);
                    return;
                }

                // Pie colours
                Color[] pieColors = {
                    new Color(63, 81, 181), new Color(76, 175, 80),  new Color(255, 152, 0),
                    new Color(244, 67, 54), new Color(0, 188, 212),  new Color(156, 39, 176),
                    new Color(255, 235, 59),new Color(96, 125, 139), new Color(121, 85, 72),
                    new Color(33, 150, 243)
                };

                int total = productSales.values().stream().mapToInt(Integer::intValue).sum();
                int diameter = Math.min(getWidth(), getHeight()) - 80;
                int cx = getWidth()  / 2 - diameter / 4;
                int cy = getHeight() / 2 - diameter / 2;

                double startAngle = 0;
                int   colorIdx   = 0;
                java.util.List<String[]> legend = new java.util.ArrayList<>();

                for (Map.Entry<String, Integer> entry : productSales.entrySet()) {
                    double pct   = entry.getValue() * 360.0 / total;
                    Color  color = pieColors[colorIdx % pieColors.length];

                    g2.setColor(color);
                    g2.fillArc(cx, cy, diameter, diameter, (int) startAngle, (int) pct);
                    // Slice border
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawArc(cx, cy, diameter, diameter, (int) startAngle, (int) pct);

                    legend.add(new String[]{entry.getKey(), String.valueOf(entry.getValue()),
                            Integer.toHexString(color.getRGB() & 0xffffff)});
                    startAngle += pct;
                    colorIdx++;
                }

                // Legend (right side)
                int legendX = cx + diameter + 14;
                int legendY = cy + 10;
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                for (String[] row : legend) {
                    Color c = Color.decode("#" + row[2]);
                    g2.setColor(c);
                    g2.fillRect(legendX, legendY - 9, 12, 12);
                    g2.setColor(new Color(60, 60, 60));
                    String name = row[0].length() > 12 ? row[0].substring(0, 12) + "..." : row[0];
                    g2.drawString(name + " (" + row[1] + ")", legendX + 16, legendY);
                    legendY += 18;
                }
            }

            { setBackground(Color.WHITE); setPreferredSize(new Dimension(0, 220)); }
        };
    }

    // ---- "No data" placeholder ----
    private void drawNoData(Graphics2D g2) {
        g2.setColor(new Color(180, 180, 180));
        g2.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        g2.drawString("No data available yet.", 30, 100);
    }
}
