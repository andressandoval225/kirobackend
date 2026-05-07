package com.supermarket.pos.repository;

import com.supermarket.pos.entity.ReturnRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for ReturnRecord entity operations.
 * 
 * Provides CRUD operations and custom query methods for managing
 * return records in the POS system.
 */
@Repository
public interface ReturnRepository extends JpaRepository<ReturnRecord, Long> {

    /**
     * Finds all return records belonging to a specific sale.
     * 
     * @param saleId the sale identifier
     * @return list of return records for the given sale
     */
    List<ReturnRecord> findBySaleId(Long saleId);

    /**
     * Calculates the total quantity of items returned for a specific sale item.
     * This is used to validate return requests and ensure that the total returned
     * quantity does not exceed the original purchased quantity.
     * 
     * @param saleItemId the sale item identifier
     * @return the sum of all return quantities for the given sale item, or 0 if no returns exist
     */
    @Query("SELECT COALESCE(SUM(r.returnQuantity), 0) FROM ReturnRecord r WHERE r.saleItem.id = :saleItemId")
    Integer sumReturnQuantityBySaleItemId(@Param("saleItemId") Long saleItemId);
}
