package com.farmlink.service;

import com.farmlink.dto.OrderResponse;
import com.farmlink.dto.PlaceOrderRequest;
import com.farmlink.dto.SalesSummary;
import com.farmlink.exception.BusinessRuleException;
import com.farmlink.exception.NotFoundException;
import com.farmlink.model.*;
import com.farmlink.repository.OrderRepository;
import com.farmlink.repository.ProductRepository;
import com.farmlink.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final ProductRepository products;
    private final UserRepository users;

    public OrderService(OrderRepository orders, ProductRepository products, UserRepository users) {
        this.orders = orders;
        this.products = products;
        this.users = users;
    }

    private User user(String email) {
        return users.findByEmail(email).orElseThrow(() -> new NotFoundException("Account not found"));
    }

    /**
     * Checkout. Runs in one transaction: if any line cannot be fulfilled, nothing is saved and no stock changes.
     * Items are grouped per farmer, so a cart with produce from two farms creates two orders.
     */
    @Transactional
    public List<OrderResponse> place(String buyerEmail, PlaceOrderRequest req) {
        User buyer = user(buyerEmail);

        // Merge duplicate lines and process in id order (consistent lock order avoids deadlocks).
        Map<Long, Integer> wanted = new TreeMap<>();
        for (PlaceOrderRequest.Item i : req.items()) {
            wanted.merge(i.productId(), i.quantity(), Integer::sum);
        }

        Map<Long, CustomerOrder> byFarmer = new LinkedHashMap<>();
        for (Map.Entry<Long, Integer> e : wanted.entrySet()) {
            Product p = products.findById(e.getKey())
                    .filter(Product::isActive)
                    .orElseThrow(() -> new BusinessRuleException("A product in your cart is no longer available."));
            int qty = e.getValue();
            if (products.deductStock(p.getId(), qty) == 0) {
                throw new BusinessRuleException("Not enough stock for " + p.getName() + ".");
            }
            CustomerOrder order = byFarmer.computeIfAbsent(p.getFarmer().getId(), id -> {
                CustomerOrder o = new CustomerOrder();
                o.setBuyer(buyer);
                o.setFarmer(p.getFarmer());
                o.setDeliveryAddress(req.deliveryAddress().trim());
                o.setNote(req.note() == null || req.note().isBlank() ? null : req.note().trim());
                return o;
            });
            OrderItem item = new OrderItem();
            item.setProductId(p.getId());
            item.setProductName(p.getName());
            item.setUnit(p.getUnit());
            item.setUnitPrice(p.getPrice()); // price taken from the database, never from the client
            item.setQuantity(qty);
            order.addItem(item);
        }

        List<OrderResponse> result = new ArrayList<>();
        for (CustomerOrder o : byFarmer.values()) {
            o.setTotal(o.getItems().stream().map(OrderItem::getLineTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            result.add(OrderResponse.from(orders.save(o)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> buyerOrders(String email) {
        return orders.findByBuyerIdOrderByCreatedAtDesc(user(email).getId())
                .stream().map(OrderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> farmerOrders(String email) {
        return orders.findByFarmerIdOrderByCreatedAtDesc(user(email).getId())
                .stream().map(OrderResponse::from).toList();
    }

    /** Buyers may cancel only while the farmer has not yet confirmed. */
    @Transactional
    public OrderResponse buyerCancel(String email, Long orderId) {
        CustomerOrder o = orders.findByIdAndBuyerId(orderId, user(email).getId())
                .orElseThrow(() -> new NotFoundException("Order not found"));
        if (o.getStatus() != OrderStatus.PLACED) {
            throw new BusinessRuleException("This order is already " + o.getStatus().name().toLowerCase()
                    + " and can no longer be cancelled. Please contact the farmer.");
        }
        return OrderResponse.from(cancelAndRestock(o));
    }

    /** Farmer moves an order forward: PLACED -> CONFIRMED -> READY -> COMPLETED, or cancels before READY. */
    @Transactional
    public OrderResponse farmerSetStatus(String email, Long orderId, OrderStatus next) {
        CustomerOrder o = orders.findByIdAndFarmerId(orderId, user(email).getId())
                .orElseThrow(() -> new NotFoundException("Order not found"));
        OrderStatus cur = o.getStatus();
        boolean ok = switch (next) {
            case CONFIRMED -> cur == OrderStatus.PLACED;
            case READY -> cur == OrderStatus.CONFIRMED;
            case COMPLETED -> cur == OrderStatus.READY;
            case CANCELLED -> cur == OrderStatus.PLACED || cur == OrderStatus.CONFIRMED;
            case PLACED -> false;
        };
        if (!ok) {
            throw new BusinessRuleException("An order that is " + cur.name().toLowerCase()
                    + " cannot be changed to " + next.name().toLowerCase() + ".");
        }
        if (next == OrderStatus.CANCELLED) {
            return OrderResponse.from(cancelAndRestock(o));
        }
        o.setStatus(next);
        return OrderResponse.from(orders.save(o));
    }

    private CustomerOrder cancelAndRestock(CustomerOrder o) {
        for (OrderItem i : o.getItems()) {
            products.restock(i.getProductId(), i.getQuantity());
        }
        o.setStatus(OrderStatus.CANCELLED);
        return orders.save(o);
    }

    @Transactional(readOnly = true)
    public SalesSummary sales(String email) {
        User farmer = user(email);
        List<CustomerOrder> all = orders.findByFarmerIdOrderByCreatedAtDesc(farmer.getId());
        BigDecimal revenue = BigDecimal.ZERO;
        long completed = 0, open = 0;
        Map<String, long[]> qty = new HashMap<>();
        Map<String, BigDecimal> rev = new HashMap<>();
        Map<String, String> units = new HashMap<>();
        for (CustomerOrder o : all) {
            if (o.getStatus() == OrderStatus.COMPLETED) {
                completed++;
                revenue = revenue.add(o.getTotal());
                for (OrderItem i : o.getItems()) {
                    qty.computeIfAbsent(i.getProductName(), k -> new long[1])[0] += i.getQuantity();
                    rev.merge(i.getProductName(), i.getLineTotal(), BigDecimal::add);
                    units.put(i.getProductName(), i.getUnit());
                }
            } else if (o.getStatus() != OrderStatus.CANCELLED) {
                open++;
            }
        }
        List<SalesSummary.TopProduct> top = qty.keySet().stream()
                .map(n -> new SalesSummary.TopProduct(n, units.get(n), qty.get(n)[0], rev.get(n)))
                .sorted(Comparator.comparing(SalesSummary.TopProduct::revenue).reversed())
                .limit(5).toList();
        long listings = products.findByFarmerIdAndActiveTrueOrderByCreatedAtDesc(farmer.getId()).size();
        return new SalesSummary(revenue, completed, open, listings, top);
    }
}
