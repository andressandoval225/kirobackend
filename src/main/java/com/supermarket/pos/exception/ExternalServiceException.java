package com.supermarket.pos.exception;

/**
 * Exception thrown when an external service (Product API, Customer API) is unavailable
 * or returns a server error (5xx) or times out.
 * Typically mapped to HTTP 503 Service Unavailable.
 */
public class ExternalServiceException extends RuntimeException {

    public ExternalServiceException(String message) {
        super(message);
    }

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
