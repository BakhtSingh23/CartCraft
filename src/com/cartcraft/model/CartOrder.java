package com.cartcraft.model;

/**
 * CartOrder – model class representing a single row in the {@code orders} table.
 *
 * Named "CartOrder" (not "Order") to avoid collision with {@code java.sql.*} types.
 *
 * Fields:
 *   id            : auto-increment primary key
 *   userId        : FK to users.id (0 / NULL for guest checkout)
 *   totalAmount   : pre-discount total
 *   discount      : discount amount
 *   finalAmount   : amount actually charged
 *   paymentMethod : "UPI" / "CARD" / "COD"
 *   status        : "COMPLETED" (currently the only status)
 *   invoiceNo     : generated invoice string
 *   createdAt     : timestamp of order creation
 */
public class CartOrder {

    private int    id;
    private int    userId;
    private double totalAmount;
    private double discount;
    private double finalAmount;
    private String paymentMethod;
    private String status;
    private String invoiceNo;
    private String createdAt;

    public CartOrder() {}

    public CartOrder(int id, int userId, double totalAmount, double discount,
                     double finalAmount, String paymentMethod,
                     String status, String invoiceNo, String createdAt) {
        this.id            = id;
        this.userId        = userId;
        this.totalAmount   = totalAmount;
        this.discount      = discount;
        this.finalAmount   = finalAmount;
        this.paymentMethod = paymentMethod;
        this.status        = status;
        this.invoiceNo     = invoiceNo;
        this.createdAt     = createdAt;
    }

    // ---- Getters ----
    public int    getId()             { return id; }
    public int    getUserId()         { return userId; }
    public double getTotalAmount()    { return totalAmount; }
    public double getDiscount()       { return discount; }
    public double getFinalAmount()    { return finalAmount; }
    public String getPaymentMethod()  { return paymentMethod; }
    public String getStatus()         { return status; }
    public String getInvoiceNo()      { return invoiceNo; }
    public String getCreatedAt()      { return createdAt; }

    // ---- Setters ----
    public void setId(int id)                       { this.id = id; }
    public void setUserId(int userId)               { this.userId = userId; }
    public void setTotalAmount(double v)            { this.totalAmount = v; }
    public void setDiscount(double v)               { this.discount = v; }
    public void setFinalAmount(double v)            { this.finalAmount = v; }
    public void setPaymentMethod(String v)          { this.paymentMethod = v; }
    public void setStatus(String v)                 { this.status = v; }
    public void setInvoiceNo(String v)              { this.invoiceNo = v; }
    public void setCreatedAt(String v)              { this.createdAt = v; }
}
