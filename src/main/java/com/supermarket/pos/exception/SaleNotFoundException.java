package com.supermarket.pos.exception;

/**
 * Exception thrown when a requested sale is not found in the database.
 * Typically mapped to HTTP 404 Not Found.
 */
public class SaleNotFoundException extends RuntimeException {

    public SaleNotFoundException(String message) {
        super(message);
    }

    public SaleNotFoundException(Long saleId) {
        super("Sale not found with ID: " + saleId);
    }
}
