package com.supermarket.pos.exception;

import com.supermarket.pos.enums.SaleStatus;

/**
 * Exception thrown when an operation is attempted on a sale that is not in a valid state
 * for that operation (e.g., trying to add items to a COMPLETED sale).
 * Typically mapped to HTTP 409 Conflict.
 */
public class InvalidSaleStateException extends RuntimeException {

    private final SaleStatus currentState;
    private final SaleStatus requestedState;

    public InvalidSaleStateException(String message, SaleStatus currentState, SaleStatus requestedState) {
        super(message);
        this.currentState = currentState;
        this.requestedState = requestedState;
    }

    public InvalidSaleStateException(SaleStatus currentState, SaleStatus requestedState) {
        super(String.format("Invalid state transition from %s to %s", currentState, requestedState));
        this.currentState = currentState;
        this.requestedState = requestedState;
    }

    public InvalidSaleStateException(String message) {
        super(message);
        this.currentState = null;
        this.requestedState = null;
    }

    public SaleStatus getCurrentState() {
        return currentState;
    }

    public SaleStatus getRequestedState() {
        return requestedState;
    }
}
