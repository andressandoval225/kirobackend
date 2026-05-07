package com.supermarket.pos.entity;

import com.supermarket.pos.enums.PaymentMethod;
import com.supermarket.pos.enums.SaleStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Sale entity.
 */
class SaleTest {

    @Test
    void testSaleCreationWithBuilder() {
        // Given
        LocalDateTime now = LocalDateTime.now();
        
        // When
        Sale sale = Sale.builder()
                .status(SaleStatus.ACTIVE)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .customerId("CUST-123")
                .subtotal(new BigDecimal("100.00"))
                .taxAmount(new BigDecimal("10.00"))
                .discountAmount(new BigDecimal("5.00"))
                .total(new BigDecimal("105.00"))
                .createdAt(now)
                .updatedAt(now)
                .build();

        // Then
        assertNotNull(sale);
        assertEquals(SaleStatus.ACTIVE, sale.getStatus());
        assertEquals("TERM-001", sale.getTerminalId());
        assertEquals("CASHIER-001", sale.getCashierId());
        assertEquals("CUST-123", sale.getCustomerId());
        assertEquals(new BigDecimal("100.00"), sale.getSubtotal());
        assertEquals(new BigDecimal("10.00"), sale.getTaxAmount());
        assertEquals(new BigDecimal("5.00"), sale.getDiscountAmount());
        assertEquals(new BigDecimal("105.00"), sale.getTotal());
        assertNotNull(sale.getItems());
        assertTrue(sale.getItems().isEmpty());
        assertNotNull(sale.getReturnRecords());
        assertTrue(sale.getReturnRecords().isEmpty());
    }

    @Test
    void testSaleDefaultValues() {
        // When
        Sale sale = Sale.builder()
                .status(SaleStatus.ACTIVE)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        // Then
        assertEquals(BigDecimal.ZERO, sale.getSubtotal());
        assertEquals(BigDecimal.ZERO, sale.getTaxAmount());
        assertEquals(BigDecimal.ZERO, sale.getDiscountAmount());
        assertEquals(BigDecimal.ZERO, sale.getTotal());
        assertNotNull(sale.getItems());
        assertTrue(sale.getItems().isEmpty());
        assertNotNull(sale.getReturnRecords());
        assertTrue(sale.getReturnRecords().isEmpty());
    }

    @Test
    void testAddItem() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.ACTIVE)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        SaleItem item = SaleItem.builder()
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("10.00"))
                .quantity(2)
                .lineTotal(new BigDecimal("20.00"))
                .build();

        // When
        sale.addItem(item);

        // Then
        assertEquals(1, sale.getItems().size());
        assertTrue(sale.getItems().contains(item));
        assertEquals(sale, item.getSale());
    }

    @Test
    void testRemoveItem() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.ACTIVE)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        SaleItem item = SaleItem.builder()
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("10.00"))
                .quantity(2)
                .lineTotal(new BigDecimal("20.00"))
                .build();

        sale.addItem(item);

        // When
        sale.removeItem(item);

        // Then
        assertEquals(0, sale.getItems().size());
        assertFalse(sale.getItems().contains(item));
        assertNull(item.getSale());
    }

    @Test
    void testAddReturnRecord() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.COMPLETED)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        SaleItem item = SaleItem.builder()
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("10.00"))
                .quantity(2)
                .lineTotal(new BigDecimal("20.00"))
                .build();

        ReturnRecord returnRecord = ReturnRecord.builder()
                .saleItem(item)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("10.00"))
                .returnedAt(LocalDateTime.now())
                .build();

        // When
        sale.addReturnRecord(returnRecord);

        // Then
        assertEquals(1, sale.getReturnRecords().size());
        assertTrue(sale.getReturnRecords().contains(returnRecord));
        assertEquals(sale, returnRecord.getSale());
    }

    @Test
    void testSaleWithPaymentMethod() {
        // Given & When
        Sale cashSale = Sale.builder()
                .status(SaleStatus.COMPLETED)
                .paymentMethod(PaymentMethod.CASH)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .total(new BigDecimal("100.00"))
                .amountTendered(new BigDecimal("120.00"))
                .changeAmount(new BigDecimal("20.00"))
                .completedAt(LocalDateTime.now())
                .build();

        Sale creditSale = Sale.builder()
                .status(SaleStatus.COMPLETED)
                .paymentMethod(PaymentMethod.CREDIT)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .customerId("CUST-123")
                .total(new BigDecimal("100.00"))
                .completedAt(LocalDateTime.now())
                .build();

        // Then
        assertEquals(PaymentMethod.CASH, cashSale.getPaymentMethod());
        assertEquals(new BigDecimal("120.00"), cashSale.getAmountTendered());
        assertEquals(new BigDecimal("20.00"), cashSale.getChangeAmount());

        assertEquals(PaymentMethod.CREDIT, creditSale.getPaymentMethod());
        assertNull(creditSale.getAmountTendered());
        assertNull(creditSale.getChangeAmount());
    }

    @Test
    void testSaleStatusTransitions() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.ACTIVE)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
                .build();

        // When - Freeze
        sale.setStatus(SaleStatus.FROZEN);
        sale.setFrozenAt(LocalDateTime.now());

        // Then
        assertEquals(SaleStatus.FROZEN, sale.getStatus());
        assertNotNull(sale.getFrozenAt());

        // When - Resume
        sale.setStatus(SaleStatus.ACTIVE);
        sale.setFrozenAt(null);

        // Then
        assertEquals(SaleStatus.ACTIVE, sale.getStatus());
        assertNull(sale.getFrozenAt());

        // When - Complete
        sale.setStatus(SaleStatus.COMPLETED);
        sale.setCompletedAt(LocalDateTime.now());

        // Then
        assertEquals(SaleStatus.COMPLETED, sale.getStatus());
        assertNotNull(sale.getCompletedAt());
    }

    @Test
    void testSaleWithMultipleItems() {
        // Given
        Sale sale = Sale.builder()
                .status(SaleStatus.ACTIVE)
                .terminalId("TERM-001")
                .cashierId("CASHIER-001")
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

        // When
        sale.addItem(item1);
        sale.addItem(item2);

        // Then
        assertEquals(2, sale.getItems().size());
        assertTrue(sale.getItems().contains(item1));
        assertTrue(sale.getItems().contains(item2));
        assertEquals(sale, item1.getSale());
        assertEquals(sale, item2.getSale());
    }
}
