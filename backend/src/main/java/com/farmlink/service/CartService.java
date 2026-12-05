package com.farmlink.service;

import com.farmlink.dto.CartResponse;
import com.farmlink.exception.BusinessRuleException;
import com.farmlink.exception.NotFoundException;
import com.farmlink.model.CartItem;
import com.farmlink.model.Product;
import com.farmlink.model.User;
import com.farmlink.repository.CartItemRepository;
import com.farmlink.repository.ProductRepository;
import com.farmlink.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {

    private final CartItemRepository cartItems;
    private final ProductRepository products;
    private final UserRepository users;

    public CartService(CartItemRepository cartItems, ProductRepository products, UserRepository users) {
        this.cartItems = cartItems;
        this.products = products;
        this.users = users;
    }

    private User buyer(String email) {
        return users.findByEmail(email).orElseThrow(() -> new NotFoundException("Account not found"));
    }

    @Transactional(readOnly = true)
    public CartResponse get(String email) {
        return CartResponse.from(cartItems.findByBuyerIdOrderByIdAsc(buyer(email).getId()));
    }

    @Transactional
    public CartResponse setQuantity(String email, Long productId, int quantity) {
        User buyer = buyer(email);
        users.lockById(buyer.getId());
        Product product = products.findById(productId).filter(Product::isActive)
                .orElseThrow(() -> new NotFoundException("This product is no longer available."));
        if (quantity > product.getQuantity()) {
            throw new BusinessRuleException("Only " + product.getQuantity() + " " + product.getUnit()
                    + " of " + product.getName() + " in stock.");
        }
        CartItem item = cartItems.findByBuyerIdAndProductId(buyer.getId(), productId).orElseGet(() -> {
            CartItem c = new CartItem();
            c.setBuyer(buyer);
            c.setProduct(product);
            return c;
        });
        item.setQuantity(quantity);
        item.setPriceSeen(product.getPrice());
        cartItems.saveAndFlush(item);
        return CartResponse.from(cartItems.findByBuyerIdOrderByIdAsc(buyer.getId()));
    }

    @Transactional
    public CartResponse remove(String email, Long productId) {
        User buyer = buyer(email);
        CartItem item = cartItems.findByBuyerIdAndProductId(buyer.getId(), productId)
                .orElseThrow(() -> new NotFoundException("That item is not in your cart."));
        cartItems.delete(item);
        cartItems.flush();
        return CartResponse.from(cartItems.findByBuyerIdOrderByIdAsc(buyer.getId()));
    }
}
