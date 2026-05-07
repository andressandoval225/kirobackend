package com.supermarket.pos.dto.request;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * Request DTO for processing a return on a completed sale.
 * Contains the list of items with quantities to return.
 */
public record ReturnRequest(
    @NotEmpty(message = "At least one item is required for return")
    List<ReturnItemRequest> items
) {
}
