package com.supermarket.pos.exception;

/**
 * Exception thrown when attempting to return a quantity that exceeds the original purchased quantity
 * or when the return quantity is invalid.
 * Typically mapped to HTTP 422 Unprocessable Entity.
 */
public class InvalidReturnQuantityException extends RuntimeException {

    private final Long itemId;
    private final Integer requestedReturnQuantity;
    private final Integer maxReturnableQuantity;

    public InvalidReturnQuantityException(String message) {
        super(message);
        this.itemId = null;
        this.requestedReturnQuantity = null;
        this.maxReturnableQuantity = null;
    }

    public InvalidReturnQuantityException(Long itemId, Integer requestedReturnQuantity, Integer maxReturnableQuantity) {
        super(String.format("Invalid return quantity for item %d: requested %d, maximum returnable %d", 
            itemId, requestedReturnQuantity, maxReturnableQuantity));
        this.itemId = itemId;
        this.requestedReturnQuantity = requestedReturnQuantity;
        this.maxReturnableQuantity = maxReturnableQuantity;
    }

    public Long getItemId() {
        return itemId;
    }

    public Integer getRequestedReturnQuantity() {
        return requestedReturnQuantity;
    }

    public Integer getMaxReturnableQuantity() {
        return maxReturnableQuantity;
    }
}
