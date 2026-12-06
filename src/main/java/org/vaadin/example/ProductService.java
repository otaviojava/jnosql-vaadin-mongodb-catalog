package org.vaadin.example;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@ApplicationScoped
public class ProductService {

    private final ProductRepository repository;

    @Inject
    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public ProductDto create(ProductDto dto) {
        return toDto(repository.save(toEntity(dto)));
    }

    public ProductDto update(ProductDto dto) {
        return toDto(repository.save(toEntity(dto)));
    }

    public Optional<ProductDto> findBySku(String sku) {
        return repository.findById(sku.strip()).map(ProductService::toDto);
    }

    public List<ProductDto> listProducts() {
        try (var products = repository.findAll()) {
            return products.map(ProductService::toDto).toList();
        }
    }

    public List<ProductDto> listByCategory(Category category) {
        return repository.findByCategory(category).stream()
                .map(ProductService::toDto)
                .toList();
    }

    public void delete(String sku) {
        repository.deleteById(sku.strip());
    }

    private static Product toEntity(ProductDto dto) {
        Objects.requireNonNull(dto, "Product is required");
        return new Product(dto.getSku(), dto.getName(), dto.getCategory(), dto.getPrice());
    }

    private static ProductDto toDto(Product product) {
        return new ProductDto(
                product.getId(), product.getName(), product.getCategory(), product.getPrice());
    }
}