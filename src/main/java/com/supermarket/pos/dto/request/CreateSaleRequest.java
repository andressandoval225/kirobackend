package com.supermarket.pos.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO for creating a new sale.
 * Customer is optional; terminal and cashier identifiers are required.
 */
public record CreateSaleRequest(
    String customerId,
    
    @NotBlank(message = "Terminal ID is required")
    String terminalId,
    
    @NotBlank(message = "Cashier ID is required")
    String cashierId
) {
}
