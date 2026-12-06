package org.vaadin.example;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA_CDI,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductMapper {

    @Mapping(target = "sku", source = "id")
    ProductDto toDto(Product product);

    @Mapping(target = "id", source = "sku")
    Product toEntity(ProductDto dto);
}
