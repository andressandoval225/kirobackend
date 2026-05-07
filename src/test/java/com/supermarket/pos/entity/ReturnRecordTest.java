package com.supermarket.pos.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the ReturnRecord entity.
 */
class ReturnRecordTest {

    @Test
    void testReturnRecordCreationWithBuilder() {
        // Given
        LocalDateTime now = LocalDateTime.now();
        Sale sale = Sale.builder()
                .id(1L)
                .build();
        
        SaleItem saleItem = SaleItem.builder()
                .id(1L)
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("10.00"))
                .quantity(2)
                .lineTotal(new BigDecimal("20.00"))
                .build();

        // When
        ReturnRecord returnRecord = ReturnRecord.builder()
                .sale(sale)
                .saleItem(saleItem)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("10.00"))
                .returnedAt(now)
                .build();

        // Then
        assertNotNull(returnRecord);
        assertEquals(sale, returnRecord.getSale());
        assertEquals(saleItem, returnRecord.getSaleItem());
        assertEquals(1, returnRecord.getReturnQuantity());
        assertEquals(new BigDecimal("10.00"), returnRecord.getRefundAmount());
        assertEquals(now, returnRecord.getReturnedAt());
    }

    @Test
    void testReturnRecordWithMultipleQuantities() {
        // Given
        Sale sale = Sale.builder()
                .id(1L)
                .build();
        
        SaleItem saleItem = SaleItem.builder()
                .id(1L)
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("15.50"))
                .quantity(5)
                .lineTotal(new BigDecimal("77.50"))
                .build();

        // When
        ReturnRecord returnRecord = ReturnRecord.builder()
                .sale(sale)
                .saleItem(saleItem)
                .returnQuantity(3)
                .refundAmount(new BigDecimal("46.50"))
                .returnedAt(LocalDateTime.now())
                .build();

        // Then
        assertEquals(3, returnRecord.getReturnQuantity());
        assertEquals(new BigDecimal("46.50"), returnRecord.getRefundAmount());
    }

    @Test
    void testReturnRecordRefundAmountPrecision() {
        // Given
        Sale sale = Sale.builder()
                .id(1L)
                .build();
        
        SaleItem saleItem = SaleItem.builder()
                .id(1L)
                .barcode("123456")
                .productName("Test Product")
                .unitPrice(new BigDecimal("12.99"))
                .quantity(2)
                .lineTotal(new BigDecimal("25.98"))
                .build();

        // When
        ReturnRecord returnRecord = ReturnRecord.builder()
                .sale(sale)
                .saleItem(saleItem)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("12.99"))
                .returnedAt(LocalDateTime.now())
                .build();

        // Then
        assertEquals(0, new BigDecimal("12.99").compareTo(returnRecord.getRefundAmount()));
        assertEquals(2, returnRecord.getRefundAmount().scale());
    }

    @Test
    void testReturnRecordBidirectionalRelationshipWithSale() {
        // Given
        Sale sale = Sale.builder()
                .id(1L)
                .build();
        
        SaleItem saleItem = SaleItem.builder()
                .id(1L)
                .build();

        ReturnRecord returnRecord = ReturnRecord.builder()
                .saleItem(saleItem)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("10.00"))
                .returnedAt(LocalDateTime.now())
                .build();

        // When
        sale.addReturnRecord(returnRecord);

        // Then
        assertEquals(sale, returnRecord.getSale());
        assertTrue(sale.getReturnRecords().contains(returnRecord));
    }

    @Test
    void testReturnRecordEqualsAndHashCode() {
        // Given
        LocalDateTime now = LocalDateTime.now();
        Sale sale = Sale.builder()
                .id(1L)
                .build();
        
        SaleItem saleItem = SaleItem.builder()
                .id(1L)
                .build();

        ReturnRecord returnRecord1 = ReturnRecord.builder()
                .id(1L)
                .sale(sale)
                .saleItem(saleItem)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("10.00"))
                .returnedAt(now)
                .build();

        ReturnRecord returnRecord2 = ReturnRecord.builder()
                .id(1L)
                .sale(sale)
                .saleItem(saleItem)
                .returnQuantity(1)
                .refundAmount(new BigDecimal("10.00"))
                .returnedAt(now)
                .build();

        // Then
        assertEquals(returnRecord1, returnRecord2);
        assertEquals(returnRecord1.hashCode(), returnRecord2.hashCode());
    }

    @Test
    void testReturnRecordToString() {
        // Given
        Sale sale = Sale.builder()
                .id(1L)
                .build();
        
        SaleItem saleItem = SaleItem.builder()
                .id(1L)
                .build();

        ReturnRecord returnRecord = ReturnRecord.builder()
                .id(1L)
                .sale(sale)
                .saleItem(saleItem)
                .returnQuantity(2)
                .refundAmount(new BigDecimal("20.00"))
                .returnedAt(LocalDateTime.now())
                .build();

        // When
        String toString = returnRecord.toString();

        // Then
        assertNotNull(toString);
        assertTrue(toString.contains("ReturnRecord"));
    }
}
