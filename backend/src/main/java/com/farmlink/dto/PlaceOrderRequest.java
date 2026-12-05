package com.farmlink.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record PlaceOrderRequest(
        @NotBlank(message = "Delivery address is required")
        @Size(max = 250, message = "Address must be at most 250 characters")
        String deliveryAddress,

        @Size(max = 300, message = "Note must be at most 300 characters")
        String note,

        @NotNull(message = "The expected total is required")
        @DecimalMin(value = "0.01", message = "The expected total must be greater than 0")
        BigDecimal expectedTotal
) {}
