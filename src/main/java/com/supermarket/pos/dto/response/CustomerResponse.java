package com.supermarket.pos.dto.response;

import com.supermarket.pos.enums.CreditStatus;

/**
 * Response DTO representing customer information.
 * Used to return customer details from the POS system.
 */
public record CustomerResponse(
    String id,
    String name,
    String documentNumber,
    CreditStatus creditStatus,
    String email,
    String phone
) {
}
