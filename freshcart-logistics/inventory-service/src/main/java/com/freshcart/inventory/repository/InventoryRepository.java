package com.freshcart.inventory.repository;

import com.freshcart.inventory.model.Inventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByProductIdAndStoreCode(Long productId, String storeCode);

    /** Row lock so concurrent orders cannot oversell the same item. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i where i.productId = :productId and i.storeCode = :storeCode")
    Optional<Inventory> lockByProductIdAndStoreCode(@Param("productId") Long productId,
                                                    @Param("storeCode") String storeCode);

    @Query("select i from Inventory i where i.quantity <= i.reorderLevel")
    List<Inventory> findLowStock();

    @Query("select i from Inventory i where i.expiryDate is not null and i.expiryDate <= :date")
    List<Inventory> findExpiringOnOrBefore(@Param("date") LocalDate date);
}
