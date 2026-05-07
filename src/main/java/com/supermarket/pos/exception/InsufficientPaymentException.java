package com.supermarket.pos.exception;

import java.math.BigDecimal;

/**
 * Exception thrown when the amount tendered for a CASH payment is less than the sale total.
 * Typically mapped to HTTP 422 Unprocessable Entity.
 */
public class InsufficientPaymentException extends RuntimeException {

    private final BigDecimal amountTendered;
    private final BigDecimal amountRequired;

    public InsufficientPaymentException(String message, BigDecimal amountTendered, BigDecimal amountRequired) {
        super(message);
        this.amountTendered = amountTendered;
        this.amountRequired = amountRequired;
    }

    public InsufficientPaymentException(BigDecimal amountTendered, BigDecimal amountRequired) {
        super(String.format("Insufficient payment: tendered %s, required %s", 
            amountTendered, amountRequired));
        this.amountTendered = amountTendered;
        this.amountRequired = amountRequired;
    }

    public BigDecimal getAmountTendered() {
        return amountTendered;
    }

    public BigDecimal getAmountRequired() {
        return amountRequired;
    }
}
