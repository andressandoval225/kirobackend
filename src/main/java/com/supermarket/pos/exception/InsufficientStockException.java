package com.supermarket.pos.exception;

/**
 * Exception thrown when attempting to checkout a sale with items that have insufficient stock.
 * Typically mapped to HTTP 409 Conflict.
 */
public class InsufficientStockException extends RuntimeException {

    private final String barcode;
    private final Integer availableQuantity;

    public InsufficientStockException(String message, String barcode, Integer availableQuantity) {
        super(message);
        this.barcode = barcode;
        this.availableQuantity = availableQuantity;
    }

    public InsufficientStockException(String barcode, Integer availableQuantity, Integer requestedQuantity) {
        super(String.format("Insufficient stock for product %s: requested %d, available %d", 
            barcode, requestedQuantity, availableQuantity));
        this.barcode = barcode;
        this.availableQuantity = availableQuantity;
    }

    public String getBarcode() {
        return barcode;
    }

    public Integer getAvailableQuantity() {
        return availableQuantity;
    }
}
