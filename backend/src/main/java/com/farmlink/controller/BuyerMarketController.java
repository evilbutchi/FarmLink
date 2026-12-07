package com.farmlink.controller;

import com.farmlink.dto.*;
import com.farmlink.model.ProductCategory;
import com.farmlink.service.CartService;
import com.farmlink.service.OrderService;
import com.farmlink.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/buyer")
public class BuyerMarketController {

    private final ProductService productService;
    private final OrderService orderService;

    private final CartService cartService;

    public BuyerMarketController(ProductService productService, OrderService orderService, CartService cartService) {
        this.cartService = cartService;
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

    @GetMapping("/cart")
    public CartResponse cart(Authentication a) {
        return cartService.get(a.getName());
    }

    @PutMapping("/cart/{productId}")
    public CartResponse setCartItem(@PathVariable Long productId, @Valid @RequestBody CartQuantityRequest req,
                                    Authentication a) {
        return cartService.setQuantity(a.getName(), productId, req.quantity());
    }

    @DeleteMapping("/cart/{productId}")
    public CartResponse removeCartItem(@PathVariable Long productId, Authentication a) {
        return cartService.remove(a.getName(), productId);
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
