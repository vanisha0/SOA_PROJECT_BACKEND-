package com.freshcart.cart.client;

import com.freshcart.cart.dto.ProductDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

/** Calls product-service by its Eureka name; the load balancer picks an instance. */
@Component
public class ProductClient {

    private final RestTemplate restTemplate;

    public ProductClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public ProductDto getProduct(Long id) {
        try {
            return restTemplate.getForObject("http://product-service/api/products/{id}", ProductDto.class, id);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product " + id + " not found");
        } catch (HttpStatusCodeException e) {
            throw new ResponseStatusException(e.getStatusCode(), "product-service error");
        } catch (RestClientException | IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "product-service is unavailable");
        }
    }
}
