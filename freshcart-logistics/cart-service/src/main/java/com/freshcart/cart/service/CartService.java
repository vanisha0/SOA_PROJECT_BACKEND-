package com.freshcart.cart.service;

import com.freshcart.cart.client.ProductClient;
import com.freshcart.cart.dto.AddItemRequest;
import com.freshcart.cart.dto.CartView;
import com.freshcart.cart.dto.ProductDto;
import com.freshcart.cart.model.CartItem;
import com.freshcart.cart.repository.CartItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {

    private final CartItemRepository repo;
    private final ProductClient productClient;

    public CartService(CartItemRepository repo, ProductClient productClient) {
        this.repo = repo;
        this.productClient = productClient;
    }

    public CartView view(Long userId) {
        List<CartItem> items = repo.findByUserId(userId);
        BigDecimal total = items.stream()
                .map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartView(items, total);
    }

    /** Adds the product (or increments its quantity) using the current catalogue name and price. */
    public CartView addItem(Long userId, AddItemRequest request) {
        ProductDto product = productClient.getProduct(request.productId());
        if (product == null || !product.active()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product is not available");
        }
        CartItem item = repo.findByUserIdAndProductId(userId, product.id()).orElseGet(() -> {
            CartItem c = new CartItem();
            c.setUserId(userId);
            c.setProductId(product.id());
            c.setQuantity(0);
            return c;
        });
        item.setProductName(product.name());
        item.setUnitPrice(product.price());
        item.setQuantity(item.getQuantity() + request.quantity());
        repo.save(item);
        return view(userId);
    }

    public CartView updateQuantity(Long userId, Long productId, int quantity) {
        CartItem item = repo.findByUserIdAndProductId(userId, productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not in cart"));
        item.setQuantity(quantity);
        repo.save(item);
        return view(userId);
    }

    @Transactional
    public CartView removeItem(Long userId, Long productId) {
        repo.deleteByUserIdAndProductId(userId, productId);
        return view(userId);
    }

    @Transactional
    public void clear(Long userId) {
        repo.deleteByUserId(userId);
    }
}
