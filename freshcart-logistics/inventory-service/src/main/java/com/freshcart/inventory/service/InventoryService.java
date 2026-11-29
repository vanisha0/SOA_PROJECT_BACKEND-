package com.freshcart.inventory.service;

import com.freshcart.inventory.dto.StockItem;
import com.freshcart.inventory.dto.StockRequest;
import com.freshcart.inventory.dto.StockUpsertRequest;
import com.freshcart.inventory.model.Inventory;
import com.freshcart.inventory.repository.InventoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class InventoryService {

    public static final String DEFAULT_STORE = "DS-001";

    private final InventoryRepository repo;

    public InventoryService(InventoryRepository repo) {
        this.repo = repo;
    }

    public Inventory get(Long productId, String storeCode) {
        return repo.findByProductIdAndStoreCode(productId, storeCode)
                .orElseThrow(() -> notFound(productId, storeCode));
    }

    public List<Inventory> all() {
        return repo.findAll();
    }

    @Transactional
    public Inventory upsert(StockUpsertRequest r) {
        String store = r.storeCode() == null || r.storeCode().isBlank() ? DEFAULT_STORE : r.storeCode();
        Inventory inv = repo.lockByProductIdAndStoreCode(r.productId(), store).orElseGet(() -> {
            Inventory n = new Inventory();
            n.setProductId(r.productId());
            n.setStoreCode(store);
            return n;
        });
        inv.setQuantity(r.quantity());
        inv.setReorderLevel(r.reorderLevel());
        inv.setExpiryDate(r.expiryDate());
        inv.setUpdatedAt(LocalDateTime.now());
        return repo.save(inv);
    }

    @Transactional
    public Inventory restock(Long productId, String storeCode, int quantity) {
        if (quantity <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "quantity must be > 0");
        }
        Inventory inv = repo.lockByProductIdAndStoreCode(productId, storeCode)
                .orElseThrow(() -> notFound(productId, storeCode));
        inv.setQuantity(inv.getQuantity() + quantity);
        inv.setUpdatedAt(LocalDateTime.now());
        return inv;
    }

    /**
     * Deducts stock for all items in one transaction: either every item is reserved or none is
     * (any exception rolls the whole transaction back). Rows are locked in productId order to avoid deadlocks.
     */
    @Transactional
    public void reserve(StockRequest req) {
        List<StockItem> items = req.items().stream()
                .sorted(Comparator.comparing(StockItem::productId)).toList();
        for (StockItem item : items) {
            Inventory inv = repo.lockByProductIdAndStoreCode(item.productId(), req.storeCode())
                    .orElseThrow(() -> notFound(item.productId(), req.storeCode()));
            if (inv.getExpiryDate() != null && inv.getExpiryDate().isBefore(LocalDate.now())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Product " + item.productId() + " is expired in store " + req.storeCode());
            }
            if (inv.getQuantity() < item.quantity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Insufficient stock for product " + item.productId() + ": requested "
                                + item.quantity() + ", available " + inv.getQuantity());
            }
            inv.setQuantity(inv.getQuantity() - item.quantity());
            inv.setUpdatedAt(LocalDateTime.now());
        }
    }

    /** Compensation: puts reserved stock back (order cancelled / order creation failed). */
    @Transactional
    public void release(StockRequest req) {
        List<StockItem> items = req.items().stream()
                .sorted(Comparator.comparing(StockItem::productId)).toList();
        for (StockItem item : items) {
            Inventory inv = repo.lockByProductIdAndStoreCode(item.productId(), req.storeCode())
                    .orElseThrow(() -> notFound(item.productId(), req.storeCode()));
            inv.setQuantity(inv.getQuantity() + item.quantity());
            inv.setUpdatedAt(LocalDateTime.now());
        }
    }

    public List<Inventory> lowStock() {
        return repo.findLowStock();
    }

    public List<Inventory> expiringWithin(int days) {
        return repo.findExpiringOnOrBefore(LocalDate.now().plusDays(days));
    }

    private ResponseStatusException notFound(Long productId, String storeCode) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND,
                "No inventory for product " + productId + " in store " + storeCode);
    }
}
