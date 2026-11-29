package com.freshcart.product.service;

import com.freshcart.product.dto.ProductRequest;
import com.freshcart.product.model.Product;
import com.freshcart.product.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository repo;

    public ProductService(ProductRepository repo) {
        this.repo = repo;
    }

    public Product create(ProductRequest r) {
        if (repo.existsBySku(r.sku())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists: " + r.sku());
        }
        Product p = new Product();
        apply(p, r);
        return repo.save(p);
    }

    public List<Product> search(String category, String keyword) {
        if (category != null && !category.isBlank()) {
            return repo.findByCategoryIgnoreCaseAndActiveTrue(category);
        }
        if (keyword != null && !keyword.isBlank()) {
            return repo.findByNameContainingIgnoreCaseAndActiveTrue(keyword);
        }
        return repo.findByActiveTrue();
    }

    public Product get(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + id));
    }

    public Product update(Long id, ProductRequest r) {
        Product p = get(id);
        if (!p.getSku().equals(r.sku()) && repo.existsBySku(r.sku())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists: " + r.sku());
        }
        apply(p, r);
        return repo.save(p);
    }

    public void delete(Long id) {
        repo.delete(get(id));
    }

    private void apply(Product p, ProductRequest r) {
        p.setName(r.name());
        p.setDescription(r.description());
        p.setCategory(r.category().toUpperCase());
        p.setSku(r.sku());
        p.setPrice(r.price());
        p.setPerishable(r.perishable());
        p.setShelfLifeDays(r.shelfLifeDays());
        p.setActive(r.active() == null || r.active());
        p.setUpdatedAt(LocalDateTime.now());
    }
}
