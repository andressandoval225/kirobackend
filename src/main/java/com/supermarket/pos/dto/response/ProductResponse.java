package com.supermarket.pos.dto.response;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.supermarket.pos.config.MoneySerializer;

import java.math.BigDecimal;

/**
 * Response DTO representing product information.
 * Used to return product details from the POS system.
 */
public record ProductResponse(
    String barcode,
    String name,
    String description,
    @JsonSerialize(using = MoneySerializer.class) BigDecimal price,
    Integer stockQuantity,
    String category
) {
}
