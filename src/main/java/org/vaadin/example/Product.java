package org.vaadin.example;

import jakarta.nosql.Column;
import jakarta.nosql.Entity;
import jakarta.nosql.Id;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Entity("products")
public class Product {

    @Id
    private String id;

    @Column
    private String name;

    @Column
    private Category category;

    @Column
    private BigDecimal price;

    Product() {
    }

    Product(String id, String name, Category category, BigDecimal price) {
        this.id = normalizeSku(id);
        updateDetails(name, category, price);
    }

    public void updateDetails(String name, Category category, BigDecimal price) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        Objects.requireNonNull(category, "Category is required");
        if (price == null || price.signum() < 0 || price.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(
                    "Price must be non-negative and have at most two decimal places");
        }

        BigDecimal normalizedPrice = price.setScale(2, RoundingMode.UNNECESSARY);
        this.name = name.strip();
        this.category = category;
        this.price = normalizedPrice;
    }

    static String normalizeSku(String sku) {
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("SKU is required");
        }
        return sku.strip();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Category getCategory() {
        return category;
    }

    public BigDecimal getPrice() {
        return price;
    }
}