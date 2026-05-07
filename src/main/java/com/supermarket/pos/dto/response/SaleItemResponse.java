package com.supermarket.pos.dto.response;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.supermarket.pos.config.MoneySerializer;

import java.math.BigDecimal;

/**
 * Response DTO representing a line item within a sale.
 * Contains product details and pricing at the time of sale.
 */
public record SaleItemResponse(
    Long id,
    String barcode,
    String productName,
    @JsonSerialize(using = MoneySerializer.class) BigDecimal unitPrice,
    Integer quantity,
    @JsonSerialize(using = MoneySerializer.class) BigDecimal lineTotal
) {
}
