package com.supermarket.pos.service;

import com.supermarket.pos.client.CustomerApiClient;
import com.supermarket.pos.client.ProductApiClient;
import com.supermarket.pos.dto.external.ExternalCustomerDto;
import com.supermarket.pos.dto.request.CheckoutRequest;
import com.supermarket.pos.dto.response.SaleItemResponse;
import com.supermarket.pos.dto.response.SaleResponse;
import com.supermarket.pos.entity.Sale;
import com.supermarket.pos.entity.SaleItem;
import com.supermarket.pos.enums.CreditStatus;
import com.supermarket.pos.enums.PaymentMethod;
import com.supermarket.pos.enums.SaleStatus;
import com.supermarket.pos.exception.*;
import com.supermarket.pos.repository.SaleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * Service for handling sale checkout operations.
 * 
 * Manages the checkout flow including stock validation, payment validation,
 * and sale completion with proper state transitions.
 */
@Service
public class CheckoutService {

    private final SaleRepository saleRepository;
    private final ProductApiClient productApiClient;
    private final CustomerApiClient customerApiClient;

    /**
     * Set of statuses from which checkout is allowed.
     */
    private static final Set<SaleStatus> CHECKOUT_ALLOWED_STATUSES = Set.of(SaleStatus.ACTIVE, SaleStatus.FROZEN);

    public CheckoutService(SaleRepository saleRepository,
                           ProductApiClient productApiClient,
                           CustomerApiClient customerApiClient) {
        this.saleRepository = saleRepository;
        this.productApiClient = productApiClient;
        this.customerApiClient = customerApiClient;
    }

    /**
     * Processes the checkout for a sale.
     * 
     * <p>The checkout flow includes:</p>
     * <ul>
     *   <li>Validating sale status is ACTIVE or FROZEN</li>
     *   <li>Validating stock for each item via ProductApiClient</li>
     *   <li>For CREDIT payments: validating customer credit status via CustomerApiClient</li>
     *   <li>For CASH payments: validating amountTendered >= subtotal and calculating change</li>
     *   <li>Transitioning sale to COMPLETED status</li>
     * </ul>
     *
     * @param saleId the sale identifier
     * @param request the checkout request containing payment method and amount tendered
     * @return SaleResponse containing the completed sale details
     * @throws SaleNotFoundException if the sale is not found
     * @throws InvalidSaleStateException if the sale status doesn't allow checkout
     * @throws InsufficientStockException if any item has insufficient stock
     * @throws CreditNotApprovedException if CREDIT payment but customer credit is not approved
     * @throws InsufficientPaymentException if CASH payment but amount tendered is less than total
     */
    @Transactional
    public SaleResponse checkout(Long saleId, CheckoutRequest request) {
        // Retrieve the sale
        Sale sale = getSaleOrThrow(saleId);

        // Validate sale status
        validateSaleStatusForCheckout(sale);

        // Validate stock for all items
        validateStockForItems(sale.getItems());

        // Process payment based on method
        PaymentMethod paymentMethod = request.paymentMethod();
        sale.setPaymentMethod(paymentMethod);

        if (paymentMethod == PaymentMethod.CREDIT) {
            processCreditPayment(sale);
        } else if (paymentMethod == PaymentMethod.CASH) {
            processCashPayment(sale, request.amountTendered());
        }

        // Transition sale to COMPLETED
        sale.setStatus(SaleStatus.COMPLETED);
        sale.setCompletedAt(LocalDateTime.now());
        sale.setFrozenAt(null); // Clear frozenAt if it was set

        // Save and return response
        Sale savedSale = saleRepository.save(sale);
        return mapToSaleResponse(savedSale);
    }

    /**
     * Retrieves a sale by ID or throws an exception if not found.
     *
     * @param saleId the sale identifier
     * @return the Sale entity
     * @throws SaleNotFoundException if the sale is not found
     */
    private Sale getSaleOrThrow(Long saleId) {
        return saleRepository.findById(saleId)
                .orElseThrow(() -> new SaleNotFoundException(saleId));
    }

    /**
     * Validates that the sale status allows checkout.
     * Only ACTIVE and FROZEN statuses are allowed.
     *
     * @param sale the sale to validate
     * @throws InvalidSaleStateException if the sale status doesn't allow checkout
     */
    private void validateSaleStatusForCheckout(Sale sale) {
        if (!CHECKOUT_ALLOWED_STATUSES.contains(sale.getStatus())) {
            throw new InvalidSaleStateException(
                    String.format("Cannot checkout sale with status %s. Allowed statuses: %s",
                            sale.getStatus(), CHECKOUT_ALLOWED_STATUSES),
                    sale.getStatus(),
                    SaleStatus.COMPLETED
            );
        }
    }

    /**
     * Validates that sufficient stock exists for all items in the sale.
     * Checks stock via the ProductApiClient for each item's barcode.
     *
     * @param items the list of sale items to validate
     * @throws InsufficientStockException if any item has insufficient stock
     */
    private void validateStockForItems(List<SaleItem> items) {
        for (SaleItem item : items) {
            Integer availableStock = productApiClient.getStockByBarcode(item.getBarcode());
            if (availableStock < item.getQuantity()) {
                throw new InsufficientStockException(
                        item.getBarcode(),
                        availableStock,
                        item.getQuantity()
                );
            }
        }
    }

    /**
     * Processes a credit payment for the sale.
     * Validates that a customer is associated with the sale and that
     * the customer's credit status is APPROVED.
     *
     * @param sale the sale to process
     * @throws CreditNotApprovedException if no customer is associated or credit is not approved
     */
    private void processCreditPayment(Sale sale) {
        String customerId = sale.getCustomerId();
        
        if (customerId == null || customerId.isBlank()) {
            throw new CreditNotApprovedException("Cannot process CREDIT payment: no customer associated with sale");
        }

        ExternalCustomerDto customer = customerApiClient.getCustomerByDocument(customerId);
        
        if (customer.creditStatus() != CreditStatus.APPROVED) {
            throw new CreditNotApprovedException(customerId, customer.creditStatus().name());
        }
    }

    /**
     * Processes a cash payment for the sale.
     * Validates that amount tendered is at least equal to the sale total
     * and calculates the change amount.
     *
     * @param sale the sale to process
     * @param amountTendered the amount of cash tendered
     * @throws InsufficientPaymentException if amount tendered is less than the sale total
     */
    private void processCashPayment(Sale sale, BigDecimal amountTendered) {
        BigDecimal total = sale.getTotal();
        
        if (amountTendered == null || amountTendered.compareTo(total) < 0) {
            BigDecimal tendered = amountTendered != null ? amountTendered : BigDecimal.ZERO;
            throw new InsufficientPaymentException(tendered, total);
        }

        sale.setAmountTendered(amountTendered);
        sale.setChangeAmount(amountTendered.subtract(total));
    }

    /**
     * Maps a Sale entity to a SaleResponse DTO.
     *
     * @param sale the sale entity
     * @return SaleResponse DTO
     */
    private SaleResponse mapToSaleResponse(Sale sale) {
        List<SaleItemResponse> itemResponses = sale.getItems().stream()
                .map(this::mapToSaleItemResponse)
                .toList();

        return new SaleResponse(
                sale.getId(),
                sale.getStatus(),
                sale.getPaymentMethod(),
                sale.getCustomerId(),
                sale.getSubtotal(),
                sale.getAmountTendered(),
                sale.getChangeAmount(),
                sale.getCreatedAt(),
                sale.getUpdatedAt(),
                sale.getFrozenAt(),
                sale.getCompletedAt(),
                itemResponses
        );
    }

    /**
     * Maps a SaleItem entity to a SaleItemResponse DTO.
     *
     * @param item the sale item entity
     * @return SaleItemResponse DTO
     */
    private SaleItemResponse mapToSaleItemResponse(SaleItem item) {
        return new SaleItemResponse(
                item.getId(),
                item.getBarcode(),
                item.getProductName(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getLineTotal()
        );
    }
}
