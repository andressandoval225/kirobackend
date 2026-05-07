package com.supermarket.pos.repository;

import com.supermarket.pos.entity.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for SaleItem entity operations.
 * 
 * Provides CRUD operations and custom query methods for managing
 * sale items within sales in the POS system.
 */
@Repository
public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {

    /**
     * Finds all sale items belonging to a specific sale.
     * 
     * @param saleId the sale identifier
     * @return list of sale items for the given sale
     */
    List<SaleItem> findBySaleId(Long saleId);
}
