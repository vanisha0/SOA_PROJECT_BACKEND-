package com.freshcart.order.service;

import com.freshcart.order.client.DownstreamClient;
import com.freshcart.order.dto.*;
import com.freshcart.order.model.Order;
import com.freshcart.order.model.OrderItem;
import com.freshcart.order.model.OrderStatus;
import com.freshcart.order.repository.OrderRepository;
import com.freshcart.order.security.AuthUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final String DEFAULT_STORE = "DS-001";

    private final OrderRepository orderRepository;
    private final DownstreamClient client;

    public OrderService(OrderRepository orderRepository, DownstreamClient client) {
        this.orderRepository = orderRepository;
        this.client = client;
    }

    /**
     * Order placement workflow:
     * 1) read the user's cart  2) reserve stock (all-or-nothing)  3) save the order
     * 4) clear the cart  5) notify the user.
     * If saving the order fails after stock was reserved, the stock is released (compensation).
     */
    public Order placeOrder(AuthUser user, PlaceOrderRequest request) {
        CartView cart = client.getCart();
        if (cart == null || cart.items() == null || cart.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty");
        }
        String store = request.storeCode() == null || request.storeCode().isBlank()
                ? DEFAULT_STORE : request.storeCode();

        StockRequest stock = new StockRequest(store,
                cart.items().stream().map(i -> new StockItem(i.productId(), i.quantity())).toList());
        client.reserveStock(stock); // throws 409 if any item lacks stock -> nothing is deducted

        Order saved;
        try {
            Order order = new Order();
            order.setUserId(user.userId());
            order.setStoreCode(store);
            order.setStatus(OrderStatus.CONFIRMED);
            order.setDeliveryAddress(request.deliveryAddress());
            BigDecimal total = BigDecimal.ZERO;
            for (CartLine line : cart.items()) {
                OrderItem item = new OrderItem();
                item.setProductId(line.productId());
                item.setProductName(line.productName());
                item.setUnitPrice(line.unitPrice());
                item.setQuantity(line.quantity());
                order.addItem(item);
                total = total.add(line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())));
            }
            order.setTotalAmount(total);
            saved = orderRepository.save(order);
        } catch (RuntimeException e) {
            client.releaseStock(stock);
            throw e;
        }

        try {
            client.clearCart();
        } catch (RuntimeException e) {
            log.warn("Order {} saved but cart could not be cleared: {}", saved.getId(), e.getMessage());
        }
        try {
            client.notifyUser(new NotificationRequest(user.userId(), saved.getId(), "ORDER_PLACED",
                    "Your order #" + saved.getId() + " is confirmed. Total: " + saved.getTotalAmount()));
        } catch (RuntimeException e) {
            log.warn("Order {} saved but notification failed: {}", saved.getId(), e.getMessage());
        }
        return saved;
    }

    public List<Order> myOrders(AuthUser user) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(user.userId());
    }

    public List<Order> allOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc();
    }

    public Order getOrder(AuthUser user, Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + id));
        assertOwnerOrAdmin(user, order);
        return order;
    }

    /** Cancels an order that has not left the store and puts the stock back. */
    public Order cancel(AuthUser user, Long id) {
        Order order = getOrder(user, id);
        if (order.getStatus() != OrderStatus.CONFIRMED && order.getStatus() != OrderStatus.PACKED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order cannot be cancelled in status " + order.getStatus());
        }
        StockRequest stock = new StockRequest(order.getStoreCode(),
                order.getItems().stream().map(i -> new StockItem(i.getProductId(), i.getQuantity())).toList());
        client.releaseStock(stock);
        order.setStatus(OrderStatus.CANCELLED);
        order.setUpdatedAt(LocalDateTime.now());
        Order saved = orderRepository.save(order);
        try {
            client.notifyUser(new NotificationRequest(order.getUserId(), order.getId(), "ORDER_CANCELLED",
                    "Your order #" + order.getId() + " was cancelled."));
        } catch (RuntimeException e) {
            log.warn("Cancel notification failed: {}", e.getMessage());
        }
        return saved;
    }

    public Order updateStatus(Long id, OrderStatus status) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + id));
        if (status == OrderStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use POST /api/orders/{id}/cancel to cancel");
        }
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order is already " + order.getStatus());
        }
        order.setStatus(status);
        order.setUpdatedAt(LocalDateTime.now());
        return orderRepository.save(order);
    }

    private void assertOwnerOrAdmin(AuthUser user, Order order) {
        if (!order.getUserId().equals(user.userId()) && !"ADMIN".equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your order");
        }
    }
}
