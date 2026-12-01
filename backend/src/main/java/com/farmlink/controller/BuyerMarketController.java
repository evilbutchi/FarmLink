package com.farmlink.controller;

import com.farmlink.dto.*;
import com.farmlink.model.ProductCategory;
import com.farmlink.service.OrderService;
import com.farmlink.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/** Buyer-only (SecurityConfig: /api/buyer/** needs ROLE_BUYER). */
@RestController
@RequestMapping("/api/buyer")
public class BuyerMarketController {

    private final ProductService productService;
    private final OrderService orderService;

    public BuyerMarketController(ProductService productService, OrderService orderService) {
        this.productService = productService;
        this.orderService = orderService;
    }

    @GetMapping("/products")
    public List<ProductResponse> browse(@RequestParam(required = false) String q,
                                        @RequestParam(required = false) ProductCategory category,
                                        @RequestParam(required = false) BigDecimal minPrice,
                                        @RequestParam(required = false) BigDecimal maxPrice,
                                        @RequestParam(required = false) String location) {
        return productService.search(q, category, minPrice, maxPrice, location);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public List<OrderResponse> checkout(@Valid @RequestBody PlaceOrderRequest req, Authentication a) {
        return orderService.place(a.getName(), req);
    }

    @GetMapping("/orders")
    public List<OrderResponse> myOrders(Authentication a) {
        return orderService.buyerOrders(a.getName());
    }

    @PostMapping("/orders/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id, Authentication a) {
        return orderService.buyerCancel(a.getName(), id);
    }
}
