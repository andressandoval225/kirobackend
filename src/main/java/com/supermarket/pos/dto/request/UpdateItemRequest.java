package com.supermarket.pos.dto.request;

import jakarta.validation.constraints.Min;

/**
 * Request DTO for updating an item's quantity in a sale.
 * Quantity must be at least 1.
 */
public record UpdateItemRequest(
    @Min(value = 1, message = "Quantity must be at least 1")
    Integer quantity
) {
}
