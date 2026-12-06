package org.vaadin.example;

import jakarta.data.repository.BasicRepository;
import jakarta.data.repository.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends BasicRepository<Product, String> {
        List<Product> findByCategory(Category category);
}
