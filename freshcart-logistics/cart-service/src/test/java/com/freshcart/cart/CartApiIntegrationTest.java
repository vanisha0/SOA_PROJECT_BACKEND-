package com.freshcart.cart;

import com.freshcart.cart.client.ProductClient;
import com.freshcart.cart.dto.ProductDto;
import com.freshcart.cart.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtService jwtService;
    @MockBean
    private ProductClient productClient; // product-service is not running in tests

    @Test
    void addingSameProductTwiceIncrementsQuantityAndComputesTotal() throws Exception {
        when(productClient.getProduct(1L)).thenReturn(new ProductDto(1L, "Milk", new BigDecimal("50.00"), true));
        String auth = "Bearer " + jwtService.generateToken(101L, "c1@freshcart.com", "CUSTOMER");

        mvc.perform(post("/api/cart/items").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":1,\"quantity\":2}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/cart/items").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":1,\"quantity\":3}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/cart").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].quantity").value(5))
                .andExpect(jsonPath("$.total").value(250.0));
    }

    @Test
    void removeAndClearEmptyTheCart() throws Exception {
        when(productClient.getProduct(2L)).thenReturn(new ProductDto(2L, "Bread", new BigDecimal("40.00"), true));
        String auth = "Bearer " + jwtService.generateToken(102L, "c2@freshcart.com", "CUSTOMER");

        mvc.perform(post("/api/cart/items").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":2,\"quantity\":1}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/cart/items/2").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
        mvc.perform(delete("/api/cart").header("Authorization", auth))
                .andExpect(status().isNoContent());
    }

    @Test
    void cartsAreIsolatedPerUserAndRequireAuth() throws Exception {
        mvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());

        String other = "Bearer " + jwtService.generateToken(103L, "c3@freshcart.com", "CUSTOMER");
        mvc.perform(get("/api/cart").header("Authorization", other))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void inactiveProductCannotBeAdded() throws Exception {
        when(productClient.getProduct(3L)).thenReturn(new ProductDto(3L, "Old", new BigDecimal("10.00"), false));
        String auth = "Bearer " + jwtService.generateToken(104L, "c4@freshcart.com", "CUSTOMER");

        mvc.perform(post("/api/cart/items").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":3,\"quantity\":1}"))
                .andExpect(status().isBadRequest());
    }
}
