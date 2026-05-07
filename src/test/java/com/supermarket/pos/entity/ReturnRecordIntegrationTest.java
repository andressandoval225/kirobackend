package com.supermarket.pos.entity;

import com.supermarket.pos.enums.SaleStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the ReturnRecord entity with JPA.
 */
@DataJpaTest
@ActiveProfiles("test")
class ReturnRecordIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void testReturnRecordPersistence() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.COMPLETED)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .subtotal(new BigDecimal("20.00"))
                .total(new BigDecimal("20.00"))
                .build();

        SaleItem saleItem = SaleItem.builder()
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("10.00"))
                .quantity(2)
                .lineTotal(new BigDecimal("20.00"))
                .build();

        sale.addItem(saleItem);

        ReturnRecord returnRecord = ReturnRecord.builder()
                .saleItem(saleItem)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("10.00"))
                .returnedAt(LocalDateTime.now())
                .build();

        sale.addReturnRecord(returnRecord);

        // When
        entityManager.persist(sale);
        entityManager.flush();
        entityManager.clear();

        // Then
        Sale foundSale = entityManager.find(Sale.class, sale.getId());
        assertNotNull(foundSale);
        assertEquals(1, foundSale.getReturnRecords().size());

        ReturnRecord foundReturnRecord = foundSale.getReturnRecords().get(0);
        assertNotNull(foundReturnRecord.getId());
        assertEquals(1, foundReturnRecord.getReturnQuantity());
        assertEquals(0, new BigDecimal("10.00").compareTo(foundReturnRecord.getRefundAmount()));
        assertNotNull(foundReturnRecord.getReturnedAt());
        assertEquals(foundSale, foundReturnRecord.getSale());
        assertNotNull(foundReturnRecord.getSaleItem());
    }

    @Test
    void testMultipleReturnRecordsPersistence() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.COMPLETED)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .subtotal(new BigDecimal("35.50"))
                .total(new BigDecimal("35.50"))
                .build();

        SaleItem item1 = SaleItem.builder()
                .barcode("123456")
                .productName("Product 1")
                .unitPrice(new BigDecimal("10.00"))
                .quantity(2)
                .lineTotal(new BigDecimal("20.00"))
                .build();

        SaleItem item2 = SaleItem.builder()
                .barcode("789012")
                .productName("Product 2")
                .unitPrice(new BigDecimal("15.50"))
                .quantity(1)
                .lineTotal(new BigDecimal("15.50"))
                .build();

        sale.addItem(item1);
        sale.addItem(item2);

        ReturnRecord return1 = ReturnRecord.builder()
                .saleItem(item1)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("10.00"))
                .returnedAt(LocalDateTime.now())
                .build();

        ReturnRecord return2 = ReturnRecord.builder()
                .saleItem(item2)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("15.50"))
                .returnedAt(LocalDateTime.now())
                .build();

        sale.addReturnRecord(return1);
        sale.addReturnRecord(return2);

        // When
        entityManager.persist(sale);
        entityManager.flush();
        entityManager.clear();

        // Then
        Sale foundSale = entityManager.find(Sale.class, sale.getId());
        assertNotNull(foundSale);
        assertEquals(2, foundSale.getReturnRecords().size());
        assertEquals(2, foundSale.getItems().size());
    }

    @Test
    void testReturnRecordCascadePersistence() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.COMPLETED)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        SaleItem saleItem = SaleItem.builder()
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("10.00"))
                .quantity(2)
                .lineTotal(new BigDecimal("20.00"))
                .build();

        sale.addItem(saleItem);

        ReturnRecord returnRecord = ReturnRecord.builder()
                .saleItem(saleItem)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("10.00"))
                .returnedAt(LocalDateTime.now())
                .build();

        sale.addReturnRecord(returnRecord);

        // When - Persist only the sale, return record should cascade
        entityManager.persist(sale);
        entityManager.flush();

        // Then
        assertNotNull(returnRecord.getId(), "ReturnRecord should have been persisted via cascade");
    }

    @Test
    void testReturnRecordRefundAmountPrecision() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.COMPLETED)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        SaleItem saleItem = SaleItem.builder()
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("12.99"))
                .quantity(3)
                .lineTotal(new BigDecimal("38.97"))
                .build();

        sale.addItem(saleItem);

        ReturnRecord returnRecord = ReturnRecord.builder()
                .saleItem(saleItem)
                .returnQuantity(2)
                .refundAmount(new BigDecimal("25.98"))
                .returnedAt(LocalDateTime.now())
                .build();

        sale.addReturnRecord(returnRecord);

        // When
        entityManager.persist(sale);
        entityManager.flush();
        entityManager.clear();

        // Then
        Sale foundSale = entityManager.find(Sale.class, sale.getId());
        ReturnRecord foundReturn = foundSale.getReturnRecords().get(0);
        assertEquals(0, new BigDecimal("25.98").compareTo(foundReturn.getRefundAmount()));
        assertEquals(2, foundReturn.getRefundAmount().scale());
    }

    @Test
    void testReturnRecordDeletion() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.COMPLETED)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        SaleItem saleItem = SaleItem.builder()
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("10.00"))
                .quantity(2)
                .lineTotal(new BigDecimal("20.00"))
                .build();

        sale.addItem(saleItem);

        ReturnRecord returnRecord = ReturnRecord.builder()
                .saleItem(saleItem)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("10.00"))
                .returnedAt(LocalDateTime.now())
                .build();

        sale.addReturnRecord(returnRecord);

        entityManager.persist(sale);
        entityManager.flush();

        Long returnRecordId = returnRecord.getId();

        // When - Delete the sale (should cascade to return records)
        entityManager.remove(sale);
        entityManager.flush();
        entityManager.clear();

        // Then
        ReturnRecord foundReturn = entityManager.find(ReturnRecord.class, returnRecordId);
        assertNull(foundReturn, "ReturnRecord should be deleted when sale is deleted");
    }

    @Test
    void testReturnRecordManyToOneRelationships() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.COMPLETED)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        SaleItem saleItem = SaleItem.builder()
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("10.00"))
                .quantity(2)
                .lineTotal(new BigDecimal("20.00"))
                .build();

        sale.addItem(saleItem);

        ReturnRecord returnRecord = ReturnRecord.builder()
                .saleItem(saleItem)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("10.00"))
                .returnedAt(LocalDateTime.now())
                .build();

        sale.addReturnRecord(returnRecord);

        // When
        entityManager.persist(sale);
        entityManager.flush();
        entityManager.clear();

        // Then
        ReturnRecord foundReturn = entityManager.find(ReturnRecord.class, returnRecord.getId());
        assertNotNull(foundReturn);
        assertNotNull(foundReturn.getSale());
        assertNotNull(foundReturn.getSaleItem());
        assertEquals(sale.getId(), foundReturn.getSale().getId());
        assertEquals(saleItem.getId(), foundReturn.getSaleItem().getId());
    }

    @Test
    void testPartialReturnScenario() {
        // Given - A completed sale with 5 items
        Sale sale = Sale.builder()
                .status(SaleStatus.PARTIALLY_RETURNED)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        SaleItem saleItem = SaleItem.builder()
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("10.00"))
                .quantity(5)
                .lineTotal(new BigDecimal("50.00"))
                .build();

        sale.addItem(saleItem);

        // First return: 2 items
        ReturnRecord firstReturn = ReturnRecord.builder()
                .saleItem(saleItem)
                .returnQuantity(2)
                .refundAmount(new BigDecimal("20.00"))
                .returnedAt(LocalDateTime.now().minusDays(1))
                .build();

        // Second return: 1 item
        ReturnRecord secondReturn = ReturnRecord.builder()
                .saleItem(saleItem)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("10.00"))
                .returnedAt(LocalDateTime.now())
                .build();

        sale.addReturnRecord(firstReturn);
        sale.addReturnRecord(secondReturn);

        // When
        entityManager.persist(sale);
        entityManager.flush();
        entityManager.clear();

        // Then
        Sale foundSale = entityManager.find(Sale.class, sale.getId());
        assertEquals(2, foundSale.getReturnRecords().size());
        
        // Calculate total returned quantity
        int totalReturned = foundSale.getReturnRecords().stream()
                .mapToInt(ReturnRecord::getReturnQuantity)
                .sum();
        assertEquals(3, totalReturned);

        // Calculate total refund amount
        BigDecimal totalRefund = foundSale.getReturnRecords().stream()
                .map(ReturnRecord::getRefundAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, new BigDecimal("30.00").compareTo(totalRefund));
    }
}
