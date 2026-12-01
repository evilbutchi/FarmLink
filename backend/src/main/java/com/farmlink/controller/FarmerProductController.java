package com.farmlink.controller;

import com.farmlink.dto.*;
import com.farmlink.service.OrderService;
import com.farmlink.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Farmer-only (SecurityConfig: /api/farmer/** needs ROLE_FARMER). The farmer is always the session user. */
@RestController
@RequestMapping("/api/farmer")
public class FarmerProductController {

    private final ProductService productService;
    private final OrderService orderService;

    public FarmerProductController(ProductService productService, OrderService orderService) {
        this.productService = productService;
        this.orderService = orderService;
    }

    @GetMapping("/products")
    public List<ProductResponse> myProducts(Authentication a) {
        return productService.listMine(a.getName());
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest req, Authentication a) {
        return productService.create(a.getName(), req);
    }

    @PutMapping("/products/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest req, Authentication a) {
        return productService.update(a.getName(), id, req);
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication a) {
        productService.delete(a.getName(), id);
    }

    @GetMapping("/orders")
    public List<OrderResponse> orders(Authentication a) {
        return orderService.farmerOrders(a.getName());
    }

    @PostMapping("/orders/{id}/status")
    public OrderResponse setStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req, Authentication a) {
        return orderService.farmerSetStatus(a.getName(), id, req.status());
    }

    @GetMapping("/sales")
    public SalesSummary sales(Authentication a) {
        return orderService.sales(a.getName());
    }
}
