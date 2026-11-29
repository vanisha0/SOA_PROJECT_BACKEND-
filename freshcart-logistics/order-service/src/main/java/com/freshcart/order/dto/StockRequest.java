package com.freshcart.order.dto;

import java.util.List;

public record StockRequest(String storeCode, List<StockItem> items) {
}
