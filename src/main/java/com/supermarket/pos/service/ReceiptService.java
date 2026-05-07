package com.supermarket.pos.service;

import com.supermarket.pos.dto.response.ReceiptItemResponse;
import com.supermarket.pos.dto.response.ReceiptResponse;
import com.supermarket.pos.entity.Sale;
import com.supermarket.pos.entity.SaleItem;
import com.supermarket.pos.enums.SaleStatus;
import com.supermarket.pos.exception.InvalidSaleStateException;
import com.supermarket.pos.exception.SaleNotFoundException;
import com.supermarket.pos.repository.SaleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Service for generating receipts for completed sales.
 * 
 * Receipts can only be generated for sales that are in COMPLETED, 
 * PARTIALLY_RETURNED, or RETURNED status.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReceiptService {

    private final SaleRepository saleRepository;

    /**
     * Valid sale statuses for which a receipt can be generated.
     */
    private static final Set<SaleStatus> RECEIPT_ALLOWED_STATUSES = EnumSet.of(
        SaleStatus.COMPLETED,
        SaleStatus.PARTIALLY_RETURNED,
        SaleStatus.RETURNED
    );

    /**
     * Generates a receipt for a sale.
     * 
     * @param saleId the ID of the sale
     * @return the receipt response containing sale details
     * @throws SaleNotFoundException if the sale does not exist
     * @throws InvalidSaleStateException if the sale is not in a valid state for receipt generation
     */
    @Transactional(readOnly = true)
    public ReceiptResponse getReceipt(Long saleId) {
        log.debug("Generating receipt for sale ID: {}", saleId);

        Sale sale = saleRepository.findById(saleId)
            .orElseThrow(() -> {
                log.warn("Sale not found with ID: {}", saleId);
                return new SaleNotFoundException(saleId);
            });

        validateSaleStatusForReceipt(sale);

        List<ReceiptItemResponse> receiptItems = buildReceiptItems(sale);

        ReceiptResponse receipt = new ReceiptResponse(
            sale.getId(),
            sale.getCompletedAt() != null ? sale.getCompletedAt() : sale.getCreatedAt(),
            receiptItems,
            sale.getSubtotal(),
            sale.getPaymentMethod(),
            sale.getAmountTendered(),
            sale.getChangeAmount(),
            sale.getStatus()
        );

        log.debug("Receipt generated successfully for sale ID: {}", saleId);
        return receipt;
    }

    /**
     * Validates that the sale is in a valid status for receipt generation.
     * 
     * @param sale the sale to validate
     * @throws InvalidSaleStateException if the sale status is not valid for receipt
     */
    private void validateSaleStatusForReceipt(Sale sale) {
        if (!RECEIPT_ALLOWED_STATUSES.contains(sale.getStatus())) {
            String message = String.format(
                "Receipt can only be generated for sales with status COMPLETED, PARTIALLY_RETURNED, or RETURNED. Current status: %s",
                sale.getStatus()
            );
            log.warn("Invalid sale status for receipt generation. Sale ID: {}, Status: {}", 
                sale.getId(), sale.getStatus());
            throw new InvalidSaleStateException(message, sale.getStatus(), null);
        }
    }

    /**
     * Builds the list of receipt items from the sale's items.
     * 
     * @param sale the sale containing items
     * @return list of receipt item responses
     */
    private List<ReceiptItemResponse> buildReceiptItems(Sale sale) {
        return sale.getItems().stream()
            .map(this::toReceiptItemResponse)
            .toList();
    }

    /**
     * Converts a SaleItem to a ReceiptItemResponse.
     * 
     * @param item the sale item to convert
     * @return the receipt item response
     */
    private ReceiptItemResponse toReceiptItemResponse(SaleItem item) {
        return new ReceiptItemResponse(
            item.getProductName(),
            item.getBarcode(),
            item.getQuantity(),
            item.getUnitPrice(),
            item.getLineTotal()
        );
    }
}
