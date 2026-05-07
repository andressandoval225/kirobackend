package com.supermarket.pos.dto.external;

import com.supermarket.pos.enums.CreditStatus;

/**
 * DTO representing customer data received from the external Customer API.
 * Used for mapping responses from the Customer API service.
 */
public record ExternalCustomerDto(
    String id,
    String name,
    String documentNumber,
    CreditStatus creditStatus,
    String email,
    String phone
) {
}
