package com.supermarket.pos.dto.request;

import com.supermarket.pos.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Request DTO for processing a sale checkout.
 * Payment method is required; amount tendered is required for CASH payments.
 */
public record CheckoutRequest(
    @NotNull(message = "Payment method is required")
    PaymentMethod paymentMethod,
    
    BigDecimal amountTendered
) {
}
