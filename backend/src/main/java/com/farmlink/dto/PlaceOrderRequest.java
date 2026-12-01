package com.farmlink.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record PlaceOrderRequest(
        @NotEmpty(message = "Your cart is empty")
        @Size(max = 50, message = "Too many items in one order")
        List<@Valid Item> items,

        @NotBlank(message = "Delivery address is required")
        @Size(max = 250, message = "Address must be at most 250 characters")
        String deliveryAddress,

        @Size(max = 300, message = "Note must be at most 300 characters")
        String note
) {
    /** The client sends only product id and quantity. Prices always come from the database. */
    public record Item(
            @NotNull Long productId,
            @NotNull @Min(value = 1, message = "Quantity must be at least 1")
            @Max(value = 10000, message = "Quantity is too large") Integer quantity) {}
}
