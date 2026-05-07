package com.supermarket.pos.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for a single item in a return request.
 * Identifies the sale item and quantity to return.
 */
public record ReturnItemRequest(
    @NotNull(message = "Item ID is required")
    Long itemId,
    
    @Min(value = 1, message = "Return quantity must be at least 1")
    Integer returnQuantity
) {
}
