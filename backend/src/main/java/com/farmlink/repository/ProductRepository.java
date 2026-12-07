package com.farmlink.repository;

import com.farmlink.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Page<Product> findByFarmerIdAndActiveTrue(Long farmerId, Pageable pageable);

    long countByFarmerIdAndActiveTrue(Long farmerId);

    Optional<Product> findByIdAndFarmerIdAndActiveTrue(Long id, Long farmerId);

    @Modifying(flushAutomatically = true)
    @Query("update Product p set p.quantity = p.quantity - :qty, p.version = p.version + 1 where p.id = :id and p.active = true and p.quantity >= :qty")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    @Modifying(flushAutomatically = true)
    @Query("update Product p set p.quantity = p.quantity + :qty, p.version = p.version + 1 where p.id = :id")
    int restock(@Param("id") Long id, @Param("qty") int qty);
}
