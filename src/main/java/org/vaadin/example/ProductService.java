package org.vaadin.example;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

@ApplicationScoped
public class ProductService {

    private final ProductRepository repository;
    private final ProductMapper mapper;

    protected ProductService() {
        this.repository = null;
        this.mapper = null;
    }

    @Inject
    public ProductService(ProductRepository repository, ProductMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public ProductDto create(ProductDto dto) {
        Objects.requireNonNull(dto, "Product is required");
        return mapper.toDto(repository.insert(mapper.toEntity(dto)));
    }

    public ProductDto update(ProductDto dto) {
        Objects.requireNonNull(dto, "Product is required");
        String sku = Product.normalizeSku(dto.getSku());
        Product product = repository.findById(sku)
                .orElseThrow(() -> new NoSuchElementException("Product not found: " + sku));

        product.updateDetails(dto.getName(), dto.getCategory(), dto.getPrice());
        return mapper.toDto(repository.update(product));
    }

    public Optional<ProductDto> findBySku(String sku) {
        return repository.findById(Product.normalizeSku(sku)).map(mapper::toDto);
    }

    public List<ProductDto> listProducts() {
        try (var products = repository.findAll()) {
            return products.map(mapper::toDto).toList();
        }
    }

    public List<ProductDto> listByCategory(Category category) {
        return repository.findByCategory(category).stream()
                .map(mapper::toDto)
                .toList();
    }

    public void delete(String sku) {
        repository.deleteById(Product.normalizeSku(sku));
    }
}
