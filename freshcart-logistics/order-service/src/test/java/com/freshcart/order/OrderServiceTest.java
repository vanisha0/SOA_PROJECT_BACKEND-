package com.freshcart.order;

import com.freshcart.order.client.DownstreamClient;
import com.freshcart.order.dto.CartLine;
import com.freshcart.order.dto.CartView;
import com.freshcart.order.dto.PlaceOrderRequest;
import com.freshcart.order.dto.StockRequest;
import com.freshcart.order.model.Order;
import com.freshcart.order.model.OrderItem;
import com.freshcart.order.model.OrderStatus;
import com.freshcart.order.repository.OrderRepository;
import com.freshcart.order.security.AuthUser;
import com.freshcart.order.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private DownstreamClient client;

    private OrderService service;
    private final AuthUser customer = new AuthUser(5L, "c@freshcart.com", "CUSTOMER");

    @BeforeEach
    void setUp() {
        service = new OrderService(orderRepository, client);
    }

    private CartView cartWithTwoLines() {
        return new CartView(List.of(
                new CartLine(1L, "Milk", new BigDecimal("50.00"), 2),
                new CartLine(2L, "Bread", new BigDecimal("40.00"), 1)), new BigDecimal("140.00"));
    }

    @Test
    void placeOrderReservesStockSavesOrderClearsCartAndNotifies() {
        when(client.getCart()).thenReturn(cartWithTwoLines());
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(10L);
            return o;
        });

        Order order = service.placeOrder(customer, new PlaceOrderRequest(null, "Hyderabad"));

        assertEquals(10L, order.getId());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        assertEquals(0, new BigDecimal("140.00").compareTo(order.getTotalAmount()));
        assertEquals(2, order.getItems().size());
        assertEquals("DS-001", order.getStoreCode());
        verify(client).reserveStock(any(StockRequest.class));
        verify(client).clearCart();
        verify(client).notifyUser(any());
    }

    @Test
    void emptyCartIsRejected() {
        when(client.getCart()).thenReturn(new CartView(List.of(), BigDecimal.ZERO));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.placeOrder(customer, new PlaceOrderRequest("DS-001", "addr")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(client, never()).reserveStock(any());
    }

    @Test
    void insufficientStockStopsTheOrder() {
        when(client.getCart()).thenReturn(cartWithTwoLines());
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient stock"))
                .when(client).reserveStock(any());

        assertThrows(ResponseStatusException.class,
                () -> service.placeOrder(customer, new PlaceOrderRequest("DS-001", "addr")));

        verify(orderRepository, never()).save(any());
        verify(client, never()).clearCart();
    }

    @Test
    void stockIsReleasedWhenSavingTheOrderFails() {
        when(client.getCart()).thenReturn(cartWithTwoLines());
        when(orderRepository.save(any(Order.class))).thenThrow(new RuntimeException("db down"));

        assertThrows(RuntimeException.class,
                () -> service.placeOrder(customer, new PlaceOrderRequest("DS-001", "addr")));

        verify(client).reserveStock(any());
        verify(client).releaseStock(any());
        verify(client, never()).clearCart();
    }

    @Test
    void cancelReleasesStockAndMarksOrderCancelled() {
        Order order = confirmedOrderOf(customer.userId());
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order cancelled = service.cancel(customer, 10L);

        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
        verify(client).releaseStock(any(StockRequest.class));
    }

    @Test
    void customerCannotReadAnotherCustomersOrder() {
        Order order = confirmedOrderOf(99L);
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.getOrder(customer, 10L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void deliveredOrderCannotBeCancelled() {
        Order order = confirmedOrderOf(customer.userId());
        order.setStatus(OrderStatus.DELIVERED);
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.cancel(customer, 10L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(client, never()).releaseStock(any());
    }

    private Order confirmedOrderOf(Long userId) {
        Order order = new Order();
        order.setId(10L);
        order.setUserId(userId);
        order.setStoreCode("DS-001");
        order.setStatus(OrderStatus.CONFIRMED);
        order.setTotalAmount(new BigDecimal("100.00"));
        OrderItem item = new OrderItem();
        item.setProductId(1L);
        item.setQuantity(2);
        order.addItem(item);
        return order;
    }
}
