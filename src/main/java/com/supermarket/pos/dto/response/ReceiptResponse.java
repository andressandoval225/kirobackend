package com.supermarket.pos.dto.response;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.supermarket.pos.config.MoneySerializer;
import com.supermarket.pos.enums.PaymentMethod;
import com.supermarket.pos.enums.SaleStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO representing a printable receipt.
 * Contains all information needed to generate a customer receipt.
 */
public record ReceiptResponse(
    Long saleId,
    LocalDateTime saleDate,
    List<ReceiptItemResponse> items,
    @JsonSerialize(using = MoneySerializer.class) BigDecimal subtotal,
    PaymentMethod paymentMethod,
    @JsonSerialize(using = MoneySerializer.class) BigDecimal amountTendered,
    @JsonSerialize(using = MoneySerializer.class) BigDecimal changeAmount,
    SaleStatus status
) {
}
