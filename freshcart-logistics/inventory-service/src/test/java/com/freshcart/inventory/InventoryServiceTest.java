package com.freshcart.inventory;

import com.freshcart.inventory.dto.StockItem;
import com.freshcart.inventory.dto.StockRequest;
import com.freshcart.inventory.dto.StockUpsertRequest;
import com.freshcart.inventory.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class InventoryServiceTest {

    @Autowired
    private InventoryService service;

    @Test
    void reserveDeductsStockAndReleaseRestoresIt() {
        service.upsert(new StockUpsertRequest(901L, "TEST-A", 10, 2, null));
        StockRequest req = new StockRequest("TEST-A", List.of(new StockItem(901L, 3)));

        service.reserve(req);
        assertEquals(7, service.get(901L, "TEST-A").getQuantity());

        service.release(req);
        assertEquals(10, service.get(901L, "TEST-A").getQuantity());
    }

    @Test
    void insufficientStockIsConflictAndNothingIsDeducted() {
        service.upsert(new StockUpsertRequest(902L, "TEST-B", 5, 1, null));
        service.upsert(new StockUpsertRequest(903L, "TEST-B", 1, 1, null));
        // 902 is available (2 <= 5) but 903 is not (2 > 1): the whole reservation must fail
        StockRequest req = new StockRequest("TEST-B", List.of(new StockItem(902L, 2), new StockItem(903L, 2)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.reserve(req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals(5, service.get(902L, "TEST-B").getQuantity());
        assertEquals(1, service.get(903L, "TEST-B").getQuantity());
    }

    @Test
    void expiredPerishableCannotBeReserved() {
        service.upsert(new StockUpsertRequest(904L, "TEST-C", 10, 1, LocalDate.now().minusDays(1)));
        StockRequest req = new StockRequest("TEST-C", List.of(new StockItem(904L, 1)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.reserve(req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void lowStockAndExpiringReports() {
        service.upsert(new StockUpsertRequest(905L, "TEST-D", 1, 5, LocalDate.now().plusDays(1)));

        assertTrue(service.lowStock().stream().anyMatch(i -> i.getProductId().equals(905L)));
        assertTrue(service.expiringWithin(2).stream().anyMatch(i -> i.getProductId().equals(905L)));
    }

    @Test
    void unknownProductIsNotFound() {
        StockRequest req = new StockRequest("TEST-E", List.of(new StockItem(999_999L, 1)));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.reserve(req));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
