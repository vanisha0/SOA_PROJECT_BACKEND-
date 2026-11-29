package com.freshcart.cart.dto;

import com.freshcart.cart.model.CartItem;

import java.math.BigDecimal;
import java.util.List;

public record CartView(List<CartItem> items, BigDecimal total) {
}
