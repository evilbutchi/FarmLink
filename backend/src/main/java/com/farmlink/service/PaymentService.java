package com.farmlink.service;

import com.farmlink.dto.OrderResponse;
import com.farmlink.dto.PaymentResponse;
import com.farmlink.exception.BusinessRuleException;
import com.farmlink.exception.NotFoundException;
import com.farmlink.model.CustomerOrder;
import com.farmlink.model.OrderStatus;
import com.farmlink.model.PaymentStatus;
import com.farmlink.model.User;
import com.farmlink.repository.OrderRepository;
import com.farmlink.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class PaymentService {

    private final OrderRepository orders;
    private final UserRepository users;
    private final PayMongoClient payMongo;
    private final String frontendUrl;

    public PaymentService(OrderRepository orders, UserRepository users, PayMongoClient payMongo,
                          @Value("${app.frontend-url}") String frontendUrl) {
        this.orders = orders;
        this.users = users;
        this.payMongo = payMongo;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    public PaymentResponse start(String email, Long orderId) {
        CustomerOrder order = owned(email, orderId);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BusinessRuleException("A cancelled order cannot be paid.");
        }
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BusinessRuleException("This order is already paid.");
        }
        if (order.getPaymentSessionId() != null) {
            PayMongoClient.SessionState state = payMongo.findSession(order.getPaymentSessionId());
            if (state.paid()) {
                markPaid(order);
                throw new BusinessRuleException("This order is already paid.");
            }
            if (!state.checkoutUrl().isEmpty()) {
                return new PaymentResponse(state.checkoutUrl());
            }
        }
        String back = frontendUrl + "/buyer/orders";
        PayMongoClient.Session session = payMongo.createSession(
                "FarmLink order #" + order.getId(),
                order.getTotal().multiply(BigDecimal.valueOf(100)).longValueExact(),
                back + "?paid=" + order.getId(),
                back);
        order.setPaymentSessionId(session.id());
        order.setPaymentStatus(PaymentStatus.PENDING);
        orders.save(order);
        return new PaymentResponse(session.checkoutUrl());
    }

    public OrderResponse verify(String email, Long orderId) {
        CustomerOrder order = owned(email, orderId);
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return OrderResponse.from(order);
        }
        if (order.getPaymentSessionId() == null) {
            throw new BusinessRuleException("No online payment has been started for this order.");
        }
        if (payMongo.findSession(order.getPaymentSessionId()).paid()) {
            return OrderResponse.from(markPaid(order));
        }
        return OrderResponse.from(order);
    }

    private CustomerOrder markPaid(CustomerOrder order) {
        order.setPaymentStatus(PaymentStatus.PAID);
        return orders.save(order);
    }

    private CustomerOrder owned(String email, Long orderId) {
        User buyer = users.findByEmail(email).orElseThrow(() -> new NotFoundException("Account not found"));
        return orders.findByIdAndBuyerId(orderId, buyer.getId())
                .orElseThrow(() -> new NotFoundException("Order not found"));
    }
}
