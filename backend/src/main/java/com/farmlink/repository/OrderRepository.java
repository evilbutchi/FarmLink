package com.farmlink.repository;

import com.farmlink.model.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    List<CustomerOrder> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);

    List<CustomerOrder> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);

    Optional<CustomerOrder> findByIdAndBuyerId(Long id, Long buyerId);

    Optional<CustomerOrder> findByIdAndFarmerId(Long id, Long farmerId);
}
