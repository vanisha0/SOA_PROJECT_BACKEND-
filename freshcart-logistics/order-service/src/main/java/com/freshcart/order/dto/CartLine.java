package com.freshcart.order.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CartLine(Long productId, String productName, BigDecimal unitPrice, int quantity) {
}
