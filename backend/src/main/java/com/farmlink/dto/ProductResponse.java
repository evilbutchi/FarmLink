package com.farmlink.dto;

import com.farmlink.model.Product;
import com.farmlink.model.ProductCategory;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id, String name, ProductCategory category, String description,
        BigDecimal price, String unit, int quantity,
        Long farmerId, String farmName, String farmLocation, Instant createdAt
) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getCategory(), p.getDescription(),
                p.getPrice(), p.getUnit(), p.getQuantity(),
                p.getFarmer().getId(), p.getFarmer().getFarmName(), p.getFarmer().getFarmLocation(),
                p.getCreatedAt());
    }
}
