package com.farmlink.dto;

import com.farmlink.model.ProductCategory;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "Product name is required")
        @Size(max = 120, message = "Name must be at most 120 characters")
        String name,

        @NotNull(message = "Choose a category")
        ProductCategory category,

        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        @DecimalMax(value = "1000000", message = "Price is too large")
        @Digits(integer = 7, fraction = 2, message = "Price can have at most 2 decimals")
        BigDecimal price,

        @NotBlank(message = "Unit is required (for example kg, bunch, piece)")
        @Size(max = 20, message = "Unit must be at most 20 characters")
        String unit,

        @NotNull(message = "Quantity is required")
        @Min(value = 0, message = "Quantity cannot be negative")
        @Max(value = 1000000, message = "Quantity is too large")
        Integer quantity
) {}
