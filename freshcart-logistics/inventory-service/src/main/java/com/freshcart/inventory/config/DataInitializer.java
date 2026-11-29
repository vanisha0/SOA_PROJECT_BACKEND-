package com.freshcart.inventory.config;

import com.freshcart.inventory.model.Inventory;
import com.freshcart.inventory.repository.InventoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    /** Demo stock for the 5 demo products (ids 1-5) in dark store DS-001, only when the table is empty. */
    @Bean
    CommandLineRunner seedInventory(InventoryRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                for (long productId = 1; productId <= 5; productId++) {
                    Inventory inv = new Inventory();
                    inv.setProductId(productId);
                    inv.setStoreCode("DS-001");
                    inv.setQuantity(100);
                    inv.setReorderLevel(10);
                    repo.save(inv);
                }
            }
        };
    }
}
