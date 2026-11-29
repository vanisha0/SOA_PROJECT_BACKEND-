package com.freshcart.product.config;

import com.freshcart.product.model.Product;
import com.freshcart.product.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class DataInitializer {

    /** Demo catalogue (only inserted when the table is empty). */
    @Bean
    CommandLineRunner seedProducts(ProductRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                repo.saveAll(List.of(
                        product("Full Cream Milk 1L", "Fresh pasteurised milk", "DAIRY", "MILK-1L", "62.00", true, 3),
                        product("Bananas 1kg", "Ripe yellow bananas", "FRUITS", "BANANA-1KG", "48.00", true, 4),
                        product("Brown Bread 400g", "Baked fresh daily", "BAKERY", "BREAD-400G", "45.00", true, 3),
                        product("Eggs (12 pack)", "Farm fresh eggs", "DAIRY", "EGGS-12", "90.00", true, 14),
                        product("Basmati Rice 5kg", "Long grain basmati", "STAPLES", "RICE-5KG", "620.00", false, null)));
            }
        };
    }

    private static Product product(String name, String desc, String category, String sku, String price,
                                   boolean perishable, Integer shelfLifeDays) {
        Product p = new Product();
        p.setName(name);
        p.setDescription(desc);
        p.setCategory(category);
        p.setSku(sku);
        p.setPrice(new BigDecimal(price));
        p.setPerishable(perishable);
        p.setShelfLifeDays(shelfLifeDays);
        return p;
    }
}
