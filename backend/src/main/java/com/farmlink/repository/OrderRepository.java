package com.farmlink.repository;

import com.farmlink.model.CustomerOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    Page<CustomerOrder> findByBuyerId(Long buyerId, Pageable pageable);

    Page<CustomerOrder> findByFarmerId(Long farmerId, Pageable pageable);

    List<CustomerOrder> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);

    Optional<CustomerOrder> findByIdAndBuyerId(Long id, Long buyerId);

    Optional<CustomerOrder> findByIdAndFarmerId(Long id, Long farmerId);
}
