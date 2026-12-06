package org.vaadin.example;

import jakarta.nosql.Column;
import jakarta.nosql.Entity;
import jakarta.nosql.Id;

import java.math.BigDecimal;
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
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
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