package com.supermarket.pos.service;

import com.supermarket.pos.client.CustomerApiClient;
import com.supermarket.pos.client.ProductApiClient;
import com.supermarket.pos.dto.external.ExternalProductDto;
import com.supermarket.pos.dto.request.AddItemRequest;
import com.supermarket.pos.dto.request.CreateSaleRequest;
import com.supermarket.pos.dto.request.UpdateItemRequest;
import com.supermarket.pos.dto.response.PagedResponse;
import com.supermarket.pos.dto.response.SaleItemResponse;
import com.supermarket.pos.dto.response.SaleResponse;
import com.supermarket.pos.entity.Sale;
import com.supermarket.pos.entity.SaleItem;
import com.supermarket.pos.enums.SaleStatus;
import com.supermarket.pos.exception.InvalidSaleStateException;
import com.supermarket.pos.exception.ResourceNotFoundException;
import com.supermarket.pos.exception.SaleNotFoundException;
import com.supermarket.pos.repository.SaleItemRepository;
import com.supermarket.pos.repository.SaleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * Service for sale-related operations.
 * Handles sale lifecycle management including creation, item management,
 * state transitions, and retrieval operations.
 */
@Service
public class SaleService {

    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final ProductApiClient productApiClient;
    private final CustomerApiClient customerApiClient;

    /**
     * Map of valid state transitions for the sale lifecycle.
     * Key: current state, Value: set of allowed target states.
     */
    private static final Map<SaleStatus, Set<SaleStatus>> VALID_TRANSITIONS = Map.of(
            SaleStatus.ACTIVE, Set.of(SaleStatus.COMPLETED, SaleStatus.CANCELLED, SaleStatus.FROZEN),
            SaleStatus.FROZEN, Set.of(SaleStatus.ACTIVE, SaleStatus.CANCELLED),
            SaleStatus.COMPLETED, Set.of(SaleStatus.RETURNED, SaleStatus.PARTIALLY_RETURNED),
            SaleStatus.PARTIALLY_RETURNED, Set.of(SaleStatus.RETURNED, SaleStatus.PARTIALLY_RETURNED)
    );

    /**
     * Set of statuses that allow item modifications (add, update, remove).
     */
    private static final Set<SaleStatus> ITEM_MODIFIABLE_STATUSES = Set.of(SaleStatus.ACTIVE, SaleStatus.FROZEN);

    public SaleService(SaleRepository saleRepository,
                       SaleItemRepository saleItemRepository,
                       ProductApiClient productApiClient,
                       CustomerApiClient customerApiClient) {
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.productApiClient = productApiClient;
        this.customerApiClient = customerApiClient;
    }

    /**
     * Creates a new sale with status ACTIVE.
     * If a customerId is provided, validates that the customer exists.
     *
     * @param request the sale creation request
     * @return SaleResponse containing the created sale details
     * @throws ResourceNotFoundException if the customer is not found
     */
    @Transactional
    public SaleResponse createSale(CreateSaleRequest request) {
        // Validate customer exists if customerId is provided
        if (request.customerId() != null && !request.customerId().isBlank()) {
            customerApiClient.getCustomerByDocument(request.customerId());
        }

        Sale sale = Sale.builder()
                .status(SaleStatus.ACTIVE)
                .customerId(request.customerId())
                .terminalId(request.terminalId())
                .cashierId(request.cashierId())
                .subtotal(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .taxAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .discountAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .total(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .items(new ArrayList<>())
                .returnRecords(new ArrayList<>())
                .build();

        Sale savedSale = saleRepository.save(sale);
        return mapToSaleResponse(savedSale);
    }

    /**
     * Retrieves a sale by its ID.
     *
     * @param saleId the sale identifier
     * @return SaleResponse containing the sale details
     * @throws SaleNotFoundException if the sale is not found
     */
    @Transactional(readOnly = true)
    public SaleResponse getSale(Long saleId) {
        Sale sale = getSaleOrThrow(saleId);
        return mapToSaleResponse(sale);
    }

    /**
     * Lists sales with optional filtering by status, date range, and customer.
     * Results are paginated.
     *
     * @param status     optional status filter
     * @param from       optional start date filter
     * @param to         optional end date filter
     * @param customerId optional customer ID filter
     * @param pageable   pagination parameters
     * @return PagedResponse containing the filtered sales
     */
    @Transactional(readOnly = true)
    public PagedResponse<SaleResponse> listSales(SaleStatus status, LocalDate from, LocalDate to,
                                                  String customerId, Pageable pageable) {
        Specification<Sale> spec = Specification.where(null);

        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }

        if (from != null) {
            LocalDateTime fromDateTime = from.atStartOfDay();
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), fromDateTime));
        }

        if (to != null) {
            LocalDateTime toDateTime = to.atTime(LocalTime.MAX);
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), toDateTime));
        }

        if (customerId != null && !customerId.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("customerId"), customerId));
        }

        // Apply default sorting by createdAt descending if not specified
        Sort sort = pageable.getSort().isUnsorted() 
                ? Sort.by(Sort.Direction.DESC, "createdAt") 
                : pageable.getSort();
        Pageable sortedPageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);

        Page<Sale> salePage = saleRepository.findAll(spec, sortedPageable);

        List<SaleResponse> content = salePage.getContent().stream()
                .map(this::mapToSaleResponse)
                .toList();

        return new PagedResponse<>(
                content,
                salePage.getNumber(),
                salePage.getSize(),
                salePage.getTotalElements(),
                salePage.getTotalPages()
        );
    }

    /**
     * Adds an item to a sale.
     * Validates that the sale status is ACTIVE or FROZEN.
     * Fetches product details from ProductApiClient and captures the unit price.
     *
     * @param saleId  the sale identifier
     * @param request the add item request
     * @return SaleResponse containing the updated sale
     * @throws SaleNotFoundException       if the sale is not found
     * @throws InvalidSaleStateException   if the sale status doesn't allow item modifications
     * @throws ResourceNotFoundException   if the product is not found
     */
    @Transactional
    public SaleResponse addItem(Long saleId, AddItemRequest request) {
        Sale sale = getSaleOrThrow(saleId);
        validateItemModificationAllowed(sale);

        // Fetch product details from Product API
        ExternalProductDto product = productApiClient.getProductByBarcode(request.barcode());

        // Create sale item with captured unit price
        BigDecimal unitPrice = product.price().setScale(2, RoundingMode.HALF_UP);
        BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(request.quantity()))
                .setScale(2, RoundingMode.HALF_UP);

        SaleItem item = SaleItem.builder()
                .sale(sale)
                .barcode(request.barcode())
                .productName(product.name())
                .unitPrice(unitPrice)
                .quantity(request.quantity())
                .lineTotal(lineTotal)
                .build();

        sale.addItem(item);
        recalculateSubtotal(sale);

        Sale savedSale = saleRepository.save(sale);
        return mapToSaleResponse(savedSale);
    }

    /**
     * Updates an item's quantity in a sale.
     * Validates that the sale status is ACTIVE or FROZEN.
     * Recalculates line total and sale subtotal.
     *
     * @param saleId  the sale identifier
     * @param itemId  the item identifier
     * @param request the update item request
     * @return SaleResponse containing the updated sale
     * @throws SaleNotFoundException       if the sale is not found
     * @throws ResourceNotFoundException   if the item is not found
     * @throws InvalidSaleStateException   if the sale status doesn't allow item modifications
     */
    @Transactional
    public SaleResponse updateItem(Long saleId, Long itemId, UpdateItemRequest request) {
        Sale sale = getSaleOrThrow(saleId);
        validateItemModificationAllowed(sale);

        SaleItem item = findItemById(sale, itemId);

        // Update quantity and recalculate line total
        item.setQuantity(request.quantity());
        item.setLineTotal(item.getUnitPrice().multiply(BigDecimal.valueOf(request.quantity()))
                .setScale(2, RoundingMode.HALF_UP));

        recalculateSubtotal(sale);

        Sale savedSale = saleRepository.save(sale);
        return mapToSaleResponse(savedSale);
    }

    /**
     * Removes an item from a sale.
     * Validates that the sale status is ACTIVE or FROZEN.
     * Recalculates the sale subtotal.
     *
     * @param saleId the sale identifier
     * @param itemId the item identifier
     * @return SaleResponse containing the updated sale
     * @throws SaleNotFoundException       if the sale is not found
     * @throws ResourceNotFoundException   if the item is not found
     * @throws InvalidSaleStateException   if the sale status doesn't allow item modifications
     */
    @Transactional
    public SaleResponse removeItem(Long saleId, Long itemId) {
        Sale sale = getSaleOrThrow(saleId);
        validateItemModificationAllowed(sale);

        SaleItem item = findItemById(sale, itemId);
        sale.removeItem(item);

        recalculateSubtotal(sale);

        Sale savedSale = saleRepository.save(sale);
        return mapToSaleResponse(savedSale);
    }

    /**
     * Cancels a sale.
     * Validates that the sale can transition from ACTIVE or FROZEN to CANCELLED.
     *
     * @param saleId the sale identifier
     * @return SaleResponse containing the cancelled sale
     * @throws SaleNotFoundException       if the sale is not found
     * @throws InvalidSaleStateException   if the state transition is invalid
     */
    @Transactional
    public SaleResponse cancelSale(Long saleId) {
        Sale sale = getSaleOrThrow(saleId);
        validateTransition(sale, SaleStatus.CANCELLED);

        sale.setStatus(SaleStatus.CANCELLED);
        sale.setFrozenAt(null); // Clear frozenAt if it was set

        Sale savedSale = saleRepository.save(sale);
        return mapToSaleResponse(savedSale);
    }

    /**
     * Freezes a sale.
     * Validates that the sale can transition from ACTIVE to FROZEN.
     * Sets the frozenAt timestamp.
     *
     * @param saleId the sale identifier
     * @return SaleResponse containing the frozen sale
     * @throws SaleNotFoundException       if the sale is not found
     * @throws InvalidSaleStateException   if the state transition is invalid
     */
    @Transactional
    public SaleResponse freezeSale(Long saleId) {
        Sale sale = getSaleOrThrow(saleId);
        validateTransition(sale, SaleStatus.FROZEN);

        sale.setStatus(SaleStatus.FROZEN);
        sale.setFrozenAt(LocalDateTime.now());

        Sale savedSale = saleRepository.save(sale);
        return mapToSaleResponse(savedSale);
    }

    /**
     * Resumes a frozen sale.
     * Validates that the sale can transition from FROZEN to ACTIVE.
     * Clears the frozenAt timestamp.
     *
     * @param saleId the sale identifier
     * @return SaleResponse containing the resumed sale
     * @throws SaleNotFoundException       if the sale is not found
     * @throws InvalidSaleStateException   if the state transition is invalid
     */
    @Transactional
    public SaleResponse resumeSale(Long saleId) {
        Sale sale = getSaleOrThrow(saleId);
        validateTransition(sale, SaleStatus.ACTIVE);

        sale.setStatus(SaleStatus.ACTIVE);
        sale.setFrozenAt(null);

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
     * Validates that a state transition is allowed.
     *
     * @param sale   the sale to validate
     * @param target the target status
     * @throws InvalidSaleStateException if the transition is invalid
     */
    private void validateTransition(Sale sale, SaleStatus target) {
        SaleStatus current = sale.getStatus();
        Set<SaleStatus> allowedTargets = VALID_TRANSITIONS.get(current);

        if (allowedTargets == null || !allowedTargets.contains(target)) {
            throw new InvalidSaleStateException(current, target);
        }
    }

    /**
     * Validates that the sale allows item modifications (status is ACTIVE or FROZEN).
     *
     * @param sale the sale to validate
     * @throws InvalidSaleStateException if the sale status doesn't allow item modifications
     */
    private void validateItemModificationAllowed(Sale sale) {
        if (!ITEM_MODIFIABLE_STATUSES.contains(sale.getStatus())) {
            throw new InvalidSaleStateException(
                    String.format("Cannot modify items in sale with status %s. Allowed statuses: %s",
                            sale.getStatus(), ITEM_MODIFIABLE_STATUSES),
                    sale.getStatus(),
                    null
            );
        }
    }

    /**
     * Recalculates the sale subtotal as the sum of all item line totals.
     * Uses BigDecimal with HALF_UP rounding mode and scale 2.
     *
     * @param sale the sale to recalculate
     */
    private void recalculateSubtotal(Sale sale) {
        BigDecimal subtotal = sale.getItems().stream()
                .map(SaleItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        sale.setSubtotal(subtotal);
        sale.setTotal(subtotal); // For now, total equals subtotal (tax and discount handled elsewhere)
    }

    /**
     * Finds an item within a sale by its ID.
     *
     * @param sale   the sale containing the item
     * @param itemId the item identifier
     * @return the SaleItem
     * @throws ResourceNotFoundException if the item is not found in the sale
     */
    private SaleItem findItemById(Sale sale, Long itemId) {
        return sale.getItems().stream()
                .filter(item -> item.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Item with ID %d not found in sale %d", itemId, sale.getId())));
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
