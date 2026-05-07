package com.supermarket.pos.exception;

/**
 * Exception thrown when attempting to checkout with CREDIT payment method
 * but the customer's credit status is not APPROVED or no customer is associated with the sale.
 * Typically mapped to HTTP 422 Unprocessable Entity.
 */
public class CreditNotApprovedException extends RuntimeException {

    public CreditNotApprovedException(String message) {
        super(message);
    }

    public CreditNotApprovedException(String customerId, String creditStatus) {
        super(String.format("Credit not approved for customer %s: credit status is %s", 
            customerId, creditStatus));
    }
}
