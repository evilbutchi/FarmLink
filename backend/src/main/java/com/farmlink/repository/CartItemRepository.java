package com.farmlink.repository;

import com.farmlink.model.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByBuyerIdOrderByIdAsc(Long buyerId);

    Optional<CartItem> findByBuyerIdAndProductId(Long buyerId, Long productId);
}
