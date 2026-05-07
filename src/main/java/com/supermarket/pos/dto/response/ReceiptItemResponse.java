package com.supermarket.pos.dto.response;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.supermarket.pos.config.MoneySerializer;

import java.math.BigDecimal;

/**
 * Response DTO representing an item on a receipt.
 * Contains simplified product and pricing information for receipt printing.
 */
public record ReceiptItemResponse(
    String productName,
    String barcode,
    Integer quantity,
    @JsonSerialize(using = MoneySerializer.class) BigDecimal unitPrice,
    @JsonSerialize(using = MoneySerializer.class) BigDecimal lineTotal
) {
}
