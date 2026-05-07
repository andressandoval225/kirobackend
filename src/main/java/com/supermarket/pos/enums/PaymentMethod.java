package com.supermarket.pos.enums;

/**
 * Represents the payment method used for a sale transaction.
 */
public enum PaymentMethod {
    /**
     * Payment made with cash. Requires amount tendered and calculates change.
     */
    CASH,
    
    /**
     * Payment made with credit. Requires customer association and credit approval.
     */
    CREDIT
}
