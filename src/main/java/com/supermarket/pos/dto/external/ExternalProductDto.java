package com.supermarket.pos.dto.external;

import java.math.BigDecimal;

/**
 * DTO representing product data received from the external Product API.
 * Used for mapping responses from the Product API service.
 */
public record ExternalProductDto(
    String barcode,
    String name,
    String description,
    BigDecimal price,
    Integer stockQuantity,
    String category
) {
}
