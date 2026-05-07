package com.supermarket.pos.repository;

import com.supermarket.pos.entity.Sale;
import com.supermarket.pos.enums.SaleStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository interface for Sale entity operations.
 * 
 * Provides CRUD operations and custom query methods for managing
 * sale transactions in the POS system.
 */
@Repository
public interface SaleRepository extends JpaRepository<Sale, Long>, JpaSpecificationExecutor<Sale> {

    /**
     * Finds all sales with a specific status that were frozen before a given cutoff time.
     * Used by the freeze expiry scheduler to identify expired frozen sales.
     * 
     * @param status the sale status to filter by (typically FROZEN)
     * @param cutoff the cutoff timestamp - sales frozen before this time are returned
     * @return list of sales matching the criteria
     */
    List<Sale> findByStatusAndFrozenAtBefore(SaleStatus status, LocalDateTime cutoff);

    /**
     * Finds all sales with a specific status created within a date range.
     * Results are paginated.
     * 
     * @param status the sale status to filter by
     * @param from the start of the date range (inclusive)
     * @param to the end of the date range (inclusive)
     * @param pageable pagination parameters
     * @return paginated list of sales matching the criteria
     */
    List<Sale> findByStatusAndCreatedAtBetween(SaleStatus status, LocalDateTime from, LocalDateTime to, Pageable pageable);

    /**
     * Finds all sales for a specific customer with a specific status.
     * Results are paginated.
     * 
     * @param customerId the customer identifier
     * @param status the sale status to filter by
     * @param pageable pagination parameters
     * @return paginated list of sales matching the criteria
     */
    List<Sale> findByCustomerIdAndStatus(String customerId, SaleStatus status, Pageable pageable);
}
