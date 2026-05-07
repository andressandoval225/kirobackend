package com.supermarket.pos.exception;

/**
 * Exception thrown when a requested resource (product, customer, etc.) is not found
 * in an external API.
 * Typically mapped to HTTP 404 Not Found.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
