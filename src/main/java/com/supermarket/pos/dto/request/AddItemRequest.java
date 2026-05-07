package com.supermarket.pos.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO for adding an item to a sale.
 * Barcode identifies the product; quantity must be at least 1.
 */
public record AddItemRequest(
    @NotBlank(message = "Barcode is required")
    String barcode,
    
    @Min(value = 1, message = "Quantity must be at least 1")
    Integer quantity
) {
}
