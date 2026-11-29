package com.freshcart.order.client;

import com.freshcart.order.dto.CartView;
import com.freshcart.order.dto.NotificationRequest;
import com.freshcart.order.dto.StockRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.function.Supplier;

/** All calls to other microservices (by Eureka name, load balanced, JWT forwarded). */
@Component
public class DownstreamClient {

    private final RestTemplate restTemplate;

    public DownstreamClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public CartView getCart() {
        return exec("cart-service", () -> restTemplate.getForObject("http://cart-service/api/cart", CartView.class));
    }

    public void clearCart() {
        exec("cart-service", () -> {
            restTemplate.delete("http://cart-service/api/cart");
            return null;
        });
    }

    public void reserveStock(StockRequest request) {
        exec("inventory-service", () -> restTemplate.postForEntity(
                "http://inventory-service/internal/inventory/reserve", request, Void.class));
    }

    public void releaseStock(StockRequest request) {
        exec("inventory-service", () -> restTemplate.postForEntity(
                "http://inventory-service/internal/inventory/release", request, Void.class));
    }

    public void notifyUser(NotificationRequest request) {
        exec("notification-service", () -> restTemplate.postForEntity(
                "http://notification-service/internal/notifications", request, Void.class));
    }

    private <T> T exec(String service, Supplier<T> call) {
        try {
            return call.get();
        } catch (HttpStatusCodeException e) {
            throw new ResponseStatusException(e.getStatusCode(), service + ": " + e.getResponseBodyAsString());
        } catch (RestClientException | IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, service + " is unavailable");
        }
    }
}
