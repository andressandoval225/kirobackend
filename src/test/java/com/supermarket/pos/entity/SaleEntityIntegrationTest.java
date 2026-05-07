package com.supermarket.pos.entity;

import com.supermarket.pos.enums.PaymentMethod;
import com.supermarket.pos.enums.SaleStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the Sale entity with JPA.
 */
@DataJpaTest
@ActiveProfiles("test")
class SaleEntityIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void testSalePersistence() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.ACTIVE)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .customerId("CUST-123")
                .subtotal(new BigDecimal("100.00"))
                .taxAmount(new BigDecimal("10.00"))
                .discountAmount(new BigDecimal("5.00"))
                .total(new BigDecimal("105.00"))
                .build();

        // When
        entityManager.persist(sale);
        entityManager.flush();
        entityManager.clear();

        // Then
        Sale foundSale = entityManager.find(Sale.class, sale.getId());
        assertNotNull(foundSale);
        assertEquals(SaleStatus.ACTIVE, foundSale.getStatus());
        assertEquals("TERM-001", foundSale.getTerminalId());
        assertEquals("CASHIER-001", foundSale.getCashierId());
        assertEquals("CUST-123", foundSale.getCustomerId());
        assertEquals(0, new BigDecimal("100.00").compareTo(foundSale.getSubtotal()));
        assertEquals(0, new BigDecimal("10.00").compareTo(foundSale.getTaxAmount()));
        assertEquals(0, new BigDecimal("5.00").compareTo(foundSale.getDiscountAmount()));
        assertEquals(0, new BigDecimal("105.00").compareTo(foundSale.getTotal()));
        assertNotNull(foundSale.getCreatedAt());
        assertNotNull(foundSale.getUpdatedAt());
    }

    @Test
    void testSaleWithItemsPersistence() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.ACTIVE)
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

        // When
        entityManager.persist(sale);
        entityManager.flush();
        entityManager.clear();

        // Then
        Sale foundSale = entityManager.find(Sale.class, sale.getId());
        assertNotNull(foundSale);
        assertEquals(2, foundSale.getItems().size());
    }

    @Test
    void testSaleAuditingFields() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.ACTIVE)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        // When
        entityManager.persist(sale);
        entityManager.flush();

        // Then
        assertNotNull(sale.getCreatedAt(), "createdAt should be automatically set");
        assertNotNull(sale.getUpdatedAt(), "updatedAt should be automatically set");
    }

    @Test
    void testSaleOrphanRemoval() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.ACTIVE)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        SaleItem item = SaleItem.builder()
                .barcode("123456")
                .productName("Product 1")
                .unitPrice(new BigDecimal("10.00"))
                .quantity(1)
                .lineTotal(new BigDecimal("10.00"))
                .build();

        sale.addItem(item);
        entityManager.persist(sale);
        entityManager.flush();

        Long itemId = item.getId();

        // When - Remove item from sale
        sale.removeItem(item);
        entityManager.flush();
        entityManager.clear();

        // Then - Item should be deleted due to orphanRemoval
        SaleItem foundItem = entityManager.find(SaleItem.class, itemId);
        assertNull(foundItem, "Item should be deleted due to orphanRemoval");
    }

    @Test
    void testSaleWithPaymentDetails() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.COMPLETED)
                .paymentMethod(PaymentMethod.CASH)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .total(new BigDecimal("100.00"))
                .amountTendered(new BigDecimal("120.00"))
                .changeAmount(new BigDecimal("20.00"))
                .build();

        // When
        entityManager.persist(sale);
        entityManager.flush();
        entityManager.clear();

        // Then
        Sale foundSale = entityManager.find(Sale.class, sale.getId());
        assertNotNull(foundSale);
        assertEquals(PaymentMethod.CASH, foundSale.getPaymentMethod());
        assertEquals(0, new BigDecimal("100.00").compareTo(foundSale.getTotal()));
        assertEquals(0, new BigDecimal("120.00").compareTo(foundSale.getAmountTendered()));
        assertEquals(0, new BigDecimal("20.00").compareTo(foundSale.getChangeAmount()));
    }

    @Test
    void testSaleStatusEnumPersistence() {
        // Test all sale statuses
        SaleStatus[] statuses = {
            SaleStatus.ACTIVE,
            SaleStatus.COMPLETED,
            SaleStatus.CANCELLED,
            SaleStatus.FROZEN,
            SaleStatus.RETURNED,
            SaleStatus.PARTIALLY_RETURNED
        };

        for (SaleStatus status : statuses) {
            // Given
            Sale sale = Sale.builder()
                    .status(status)
                    .terminalId("TERM-001")
                    .cashierId("CASHIER-001")
                    .build();

            // When
            entityManager.persist(sale);
            entityManager.flush();
            entityManager.clear();

            // Then
            Sale foundSale = entityManager.find(Sale.class, sale.getId());
            assertNotNull(foundSale);
            assertEquals(status, foundSale.getStatus());
        }
    }
}
