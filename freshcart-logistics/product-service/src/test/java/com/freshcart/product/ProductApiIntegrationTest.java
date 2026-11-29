package com.freshcart.product;

import com.freshcart.product.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtService jwtService;

    private String bearer(String role) {
        return "Bearer " + jwtService.generateToken(1L, role.toLowerCase() + "@freshcart.com", role);
    }

    private String productJson(String sku, String price) {
        return "{\"name\":\"Test Milk\",\"description\":\"desc\",\"category\":\"dairy\",\"sku\":\"" + sku
                + "\",\"price\":" + price + ",\"perishable\":true,\"shelfLifeDays\":5}";
    }

    @Test
    void adminCanCreateAndCustomerCanRead() throws Exception {
        mvc.perform(post("/api/products").header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(productJson("IT-SKU-1", "45.50")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("DAIRY"))
                .andExpect(jsonPath("$.id").isNumber());

        mvc.perform(get("/api/products").header("Authorization", bearer("CUSTOMER")))
                .andExpect(status().isOk());
    }

    @Test
    void customerCannotCreateProduct() throws Exception {
        mvc.perform(post("/api/products").header("Authorization", bearer("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(productJson("IT-SKU-2", "10.00")))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateSkuIsConflictAndInvalidPriceIsBadRequest() throws Exception {
        mvc.perform(post("/api/products").header("Authorization", bearer("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(productJson("IT-SKU-3", "20.00")))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/products").header("Authorization", bearer("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(productJson("IT-SKU-3", "20.00")))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/products").header("Authorization", bearer("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(productJson("IT-SKU-4", "-5")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminCanUpdateAndDelete() throws Exception {
        String created = mvc.perform(post("/api/products").header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(productJson("IT-SKU-5", "30.00")))
                .andReturn().getResponse().getContentAsString();
        Integer id = com.jayway.jsonpath.JsonPath.read(created, "$.id");

        mvc.perform(put("/api/products/" + id).header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(productJson("IT-SKU-5", "33.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(33.00));

        mvc.perform(delete("/api/products/" + id).header("Authorization", bearer("ADMIN")))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/products/" + id).header("Authorization", bearer("ADMIN")))
                .andExpect(status().isNotFound());
    }
}
