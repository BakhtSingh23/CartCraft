package com.cartcraft.model;

/**
 * Product – model class representing a single row in the {@code products} table.
 *
 * Fields:
 *   productId : auto-increment primary key
 *   name      : product display name
 *   price     : unit price (INR)
 *   stock     : current inventory count
 */
public class Product {

    private int    productId;
    private String name;
    private double price;
    private int    stock;

    public Product(int productId, String name, double price, int stock) {
        this.productId = productId;
        this.name      = name;
        this.price     = price;
        this.stock     = stock;
    }

    // ---- Getters ----
    public int    getProductId() { return productId; }
    public String getName()      { return name; }
    public double getPrice()     { return price; }
    public int    getStock()     { return stock; }
}
