package com.farmlink.dto;

import com.farmlink.model.CartItem;
import com.farmlink.model.Product;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(List<Line> items, BigDecimal total) {

    public record Line(Long productId, String name, String unit, BigDecimal price, BigDecimal previousPrice,
                       boolean priceChanged, int quantity, int stock, boolean available, String farmName) {}

    public static CartResponse from(List<CartItem> cart) {
        List<Line> lines = cart.stream().map(c -> {
            Product p = c.getProduct();
            return new Line(p.getId(), p.getName(), p.getUnit(), p.getPrice(), c.getPriceSeen(),
                    p.getPrice().compareTo(c.getPriceSeen()) != 0, c.getQuantity(), p.getQuantity(),
                    p.isActive() && p.getQuantity() >= c.getQuantity(), p.getFarmer().getFarmName());
        }).toList();
        BigDecimal total = lines.stream()
                .map(l -> l.price().multiply(BigDecimal.valueOf(l.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(lines, total);
    }
}
