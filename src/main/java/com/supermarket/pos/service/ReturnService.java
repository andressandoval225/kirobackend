package com.supermarket.pos.service;

import com.supermarket.pos.dto.request.ReturnItemRequest;
import com.supermarket.pos.dto.request.ReturnRequest;
import com.supermarket.pos.dto.response.SaleItemResponse;
import com.supermarket.pos.dto.response.SaleResponse;
import com.supermarket.pos.entity.ReturnRecord;
import com.supermarket.pos.entity.Sale;
import com.supermarket.pos.entity.SaleItem;
import com.supermarket.pos.enums.SaleStatus;
import com.supermarket.pos.exception.InvalidReturnQuantityException;
import com.supermarket.pos.exception.InvalidSaleStateException;
import com.supermarket.pos.exception.ResourceNotFoundException;
import com.supermarket.pos.exception.SaleNotFoundException;
import com.supermarket.pos.repository.ReturnRepository;
import com.supermarket.pos.repository.SaleItemRepository;
import com.supermarket.pos.repository.SaleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Service for handling sale return operations.
 * 
 * Manages the return flow including quantity validation, return record creation,
 * and sale status updates based on return completeness.
 */
@Service
public class ReturnService {

    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final ReturnRepository returnRepository;

    /**
     * Set of statuses from which returns are allowed.
     */
    private static final Set<SaleStatus> RETURN_ALLOWED_STATUSES = Set.of(
            SaleStatus.COMPLETED, 
            SaleStatus.PARTIALLY_RETURNED
    );

    public ReturnService(SaleRepository saleRepository,
                         SaleItemRepository saleItemRepository,
                         ReturnRepository returnRepository) {
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.returnRepository = returnRepository;
    }

    /**
     * Processes a return for a completed sale.
     * 
     * <p>The return flow includes:</p>
     * <ul>
     *   <li>Validating sale status is COMPLETED or PARTIALLY_RETURNED</li>
     *   <li>For each return item:
     *     <ul>
     *       <li>Fetching the SaleItem and validating it belongs to the sale</li>
     *       <li>Calculating already-returned quantity via ReturnRepository</li>
     *       <li>Validating returnQuantity + alreadyReturned &lt;= originalQuantity</li>
     *       <li>Creating ReturnRecord with refundAmount = unitPrice × returnQuantity</li>
     *     </ul>
     *   </li>
     *   <li>Determining new sale status: RETURNED if all items fully returned, else PARTIALLY_RETURNED</li>
     *   <li>Saving all ReturnRecords and updated Sale</li>
     * </ul>
     *
     * @param saleId the sale identifier
     * @param request the return request containing items to return
     * @return SaleResponse containing the updated sale details
     * @throws SaleNotFoundException if the sale is not found
     * @throws InvalidSaleStateException if the sale status doesn't allow returns
     * @throws ResourceNotFoundException if a sale item is not found
     * @throws InvalidReturnQuantityException if return quantity exceeds returnable quantity
     */
    @Transactional
    public SaleResponse processReturn(Long saleId, ReturnRequest request) {
        // Retrieve the sale
        Sale sale = getSaleOrThrow(saleId);

        // Validate sale status
        validateSaleStatusForReturn(sale);

        // Process each return item
        List<ReturnRecord> returnRecords = new ArrayList<>();
        for (ReturnItemRequest itemRequest : request.items()) {
            ReturnRecord record = processReturnItem(sale, itemRequest);
            returnRecords.add(record);
        }

        // Save all return records
        returnRepository.saveAll(returnRecords);

        // Add return records to sale
        for (ReturnRecord record : returnRecords) {
            sale.addReturnRecord(record);
        }

        // Determine new sale status
        SaleStatus newStatus = determineNewSaleStatus(sale);
        sale.setStatus(newStatus);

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
     * Validates that the sale status allows returns.
     * Only COMPLETED and PARTIALLY_RETURNED statuses are allowed.
     *
     * @param sale the sale to validate
     * @throws InvalidSaleStateException if the sale status doesn't allow returns
     */
    private void validateSaleStatusForReturn(Sale sale) {
        if (!RETURN_ALLOWED_STATUSES.contains(sale.getStatus())) {
            throw new InvalidSaleStateException(
                    String.format("Cannot process return for sale with status %s. Allowed statuses: %s",
                            sale.getStatus(), RETURN_ALLOWED_STATUSES),
                    sale.getStatus(),
                    null
            );
        }
    }

    /**
     * Processes a single return item from the request.
     * 
     * @param sale the sale entity
     * @param itemRequest the return item request
     * @return the created ReturnRecord
     * @throws ResourceNotFoundException if the sale item is not found in the sale
     * @throws InvalidReturnQuantityException if the return quantity exceeds the returnable quantity
     */
    private ReturnRecord processReturnItem(Sale sale, ReturnItemRequest itemRequest) {
        // Fetch the SaleItem and validate it belongs to the sale
        SaleItem saleItem = findSaleItemById(sale, itemRequest.itemId());

        // Calculate already-returned quantity
        Integer alreadyReturned = returnRepository.sumReturnQuantityBySaleItemId(saleItem.getId());

        // Calculate maximum returnable quantity
        Integer originalQuantity = saleItem.getQuantity();
        Integer maxReturnable = originalQuantity - alreadyReturned;

        // Validate return quantity
        if (itemRequest.returnQuantity() > maxReturnable) {
            throw new InvalidReturnQuantityException(
                    itemRequest.itemId(),
                    itemRequest.returnQuantity(),
                    maxReturnable
            );
        }

        // Calculate refund amount
        BigDecimal refundAmount = saleItem.getUnitPrice()
                .multiply(BigDecimal.valueOf(itemRequest.returnQuantity()))
                .setScale(2, RoundingMode.HALF_UP);

        // Create ReturnRecord
        return ReturnRecord.builder()
                .sale(sale)
                .saleItem(saleItem)
                .returnQuantity(itemRequest.returnQuantity())
                .refundAmount(refundAmount)
                .returnedAt(LocalDateTime.now())
                .build();
    }

    /**
     * Finds a SaleItem within a sale by its ID.
     *
     * @param sale the sale containing the item
     * @param itemId the item identifier
     * @return the SaleItem
     * @throws ResourceNotFoundException if the item is not found in the sale
     */
    private SaleItem findSaleItemById(Sale sale, Long itemId) {
        return sale.getItems().stream()
                .filter(item -> item.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Item with ID %d not found in sale %d", itemId, sale.getId())));
    }

    /**
     * Determines the new sale status based on whether all items are fully returned.
     * 
     * @param sale the sale entity
     * @return RETURNED if all items are fully returned, PARTIALLY_RETURNED otherwise
     */
    private SaleStatus determineNewSaleStatus(Sale sale) {
        for (SaleItem item : sale.getItems()) {
            Integer alreadyReturned = returnRepository.sumReturnQuantityBySaleItemId(item.getId());
            if (alreadyReturned < item.getQuantity()) {
                return SaleStatus.PARTIALLY_RETURNED;
            }
        }
        return SaleStatus.RETURNED;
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
