package com.farmlink.service;

import com.farmlink.dto.ProductRequest;
import com.farmlink.dto.ProductResponse;
import com.farmlink.exception.NotFoundException;
import com.farmlink.model.Product;
import com.farmlink.model.ProductCategory;
import com.farmlink.model.User;
import com.farmlink.repository.ProductRepository;
import com.farmlink.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository products;
    private final UserRepository users;

    public ProductService(ProductRepository products, UserRepository users) {
        this.products = products;
        this.users = users;
    }

    private User farmer(String email) {
        return users.findByEmail(email).orElseThrow(() -> new NotFoundException("Account not found"));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listMine(String email) {
        return products.findByFarmerIdAndActiveTrueOrderByCreatedAtDesc(farmer(email).getId())
                .stream().map(ProductResponse::from).toList();
    }

    @Transactional
    public ProductResponse create(String email, ProductRequest req) {
        Product p = new Product();
        p.setFarmer(farmer(email));
        apply(p, req);
        return ProductResponse.from(products.save(p));
    }

    /** The farmer id comes from the session and is part of the lookup, so a farmer can only touch own listings. */
    @Transactional
    public ProductResponse update(String email, Long id, ProductRequest req) {
        Product p = owned(email, id);
        apply(p, req);
        return ProductResponse.from(products.save(p));
    }

    @Transactional
    public void delete(String email, Long id) {
        Product p = owned(email, id);
        p.setActive(false);
        products.save(p);
    }

    private Product owned(String email, Long id) {
        return products.findByIdAndFarmerIdAndActiveTrue(id, farmer(email).getId())
                .orElseThrow(() -> new NotFoundException("Listing not found"));
    }

    private void apply(Product p, ProductRequest r) {
        p.setName(r.name().trim());
        p.setCategory(r.category());
        p.setDescription(r.description() == null || r.description().isBlank() ? null : r.description().trim());
        p.setPrice(r.price());
        p.setUnit(r.unit().trim());
        p.setQuantity(r.quantity());
    }

    /** Marketplace search. Every filter is optional; only active, in-stock products are returned. */
    @Transactional(readOnly = true)
    public List<ProductResponse> search(String q, ProductCategory category,
                                        BigDecimal minPrice, BigDecimal maxPrice, String location) {
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.isTrue(root.get("active")));
            ps.add(cb.greaterThan(root.get("quantity"), 0));
            if (category != null) ps.add(cb.equal(root.get("category"), category));
            if (minPrice != null) ps.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            if (maxPrice != null) ps.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            if (q != null && !q.isBlank()) {
                String like = "%" + escape(q.trim().toLowerCase()) + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("description"), "")), like, '\\')));
            }
            if (location != null && !location.isBlank()) {
                String like = "%" + escape(location.trim().toLowerCase()) + "%";
                ps.add(cb.like(cb.lower(cb.coalesce(root.get("farmer").<String>get("farmLocation"), "")), like, '\\'));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return products.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream().map(ProductResponse::from).toList();
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
