package com.supermarket.pos.dto.response;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.supermarket.pos.config.MoneySerializer;
import com.supermarket.pos.enums.PaymentMethod;
import com.supermarket.pos.enums.SaleStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO representing a complete sale transaction.
 * Contains all sale details including items, payment information, and timestamps.
 */
public record SaleResponse(
    Long id,
    SaleStatus status,
    PaymentMethod paymentMethod,
    String customerId,
    @JsonSerialize(using = MoneySerializer.class) BigDecimal subtotal,
    @JsonSerialize(using = MoneySerializer.class) BigDecimal amountTendered,
    @JsonSerialize(using = MoneySerializer.class) BigDecimal changeAmount,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    LocalDateTime frozenAt,
    LocalDateTime completedAt,
    List<SaleItemResponse> items
) {
}
