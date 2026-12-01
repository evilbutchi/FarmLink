package com.farmlink.dto;

import java.math.BigDecimal;
import java.util.List;

public record SalesSummary(
        BigDecimal totalRevenue, long completedOrders, long openOrders, long activeListings,
        List<TopProduct> topProducts
) {
    public record TopProduct(String productName, String unit, long quantitySold, BigDecimal revenue) {}
}
