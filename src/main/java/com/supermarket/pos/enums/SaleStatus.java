package com.supermarket.pos.enums;

/**
 * Represents the lifecycle status of a sale transaction.
 * 
 * Valid state transitions:
 * - ACTIVE → COMPLETED (via checkout)
 * - ACTIVE → CANCELLED (via cancel)
 * - ACTIVE → FROZEN (via freeze)
 * - FROZEN → ACTIVE (via resume)
 * - FROZEN → CANCELLED (via cancel or timeout expiry)
 * - COMPLETED → RETURNED (via full return)
 * - COMPLETED → PARTIALLY_RETURNED (via partial return)
 * - PARTIALLY_RETURNED → RETURNED (via return of remaining items)
 * - PARTIALLY_RETURNED → PARTIALLY_RETURNED (via additional partial return)
 */
public enum SaleStatus {
    /**
     * Sale is currently active and items can be added, updated, or removed.
     */
    ACTIVE,
    
    /**
     * Sale has been successfully checked out and payment has been processed.
     */
    COMPLETED,
    
    /**
     * Sale has been cancelled and will not be completed.
     */
    CANCELLED,
    
    /**
     * Sale has been temporarily suspended and will expire after a configurable timeout.
     */
    FROZEN,
    
    /**
     * All items in the sale have been fully returned.
     */
    RETURNED,
    
    /**
     * Some items or partial quantities have been returned, but not all.
     */
    PARTIALLY_RETURNED
}
