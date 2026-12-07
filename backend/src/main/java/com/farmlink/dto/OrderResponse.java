package com.farmlink.dto;

import com.farmlink.model.CustomerOrder;
import com.farmlink.model.OrderStatus;
import com.farmlink.model.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id, OrderStatus status, PaymentStatus paymentStatus, BigDecimal total, String deliveryAddress, String note,
        Long buyerId, String buyerName, String buyerPhone,
        Long farmerId, String farmName, String farmLocation,
        Instant createdAt, List<Line> items
) {
    public record Line(Long productId, String productName, String unit,
                       BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {}

    public static OrderResponse from(CustomerOrder o) {
        return new OrderResponse(o.getId(), o.getStatus(), o.getPaymentStatus(), o.getTotal(), o.getDeliveryAddress(), o.getNote(),
                o.getBuyer().getId(), o.getBuyer().getFullName(), o.getBuyer().getPhone(),
                o.getFarmer().getId(), o.getFarmer().getFarmName(), o.getFarmer().getFarmLocation(),
                o.getCreatedAt(),
                o.getItems().stream().map(i -> new Line(i.getProductId(), i.getProductName(), i.getUnit(),
                        i.getUnitPrice(), i.getQuantity(), i.getLineTotal())).toList());
    }
}
