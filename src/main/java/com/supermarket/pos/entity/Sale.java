package com.supermarket.pos.entity;

import com.supermarket.pos.enums.PaymentMethod;
import com.supermarket.pos.enums.SaleStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entity representing a sale transaction in the POS system.
 * 
 * A sale groups one or more sale items, a payment method, and tracks
 * the complete lifecycle from creation through completion or cancellation.
 */
@Entity
@Table(name = "sale")
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Sale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SaleStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 10)
    private PaymentMethod paymentMethod;

    @Column(name = "customer_id", length = 100)
    private String customerId;

    @Column(name = "terminal_id", nullable = false, length = 100)
    private String terminalId;

    @Column(name = "cashier_id", nullable = false, length = 100)
    private String cashierId;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "amount_tendered", precision = 19, scale = 2)
    private BigDecimal amountTendered;

    @Column(name = "change_amount", precision = 19, scale = 2)
    private BigDecimal changeAmount;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "frozen_at")
    private LocalDateTime frozenAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<SaleItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL)
    @Builder.Default
    private List<ReturnRecord> returnRecords = new ArrayList<>();

    /**
     * Helper method to add a sale item to this sale.
     * Maintains bidirectional relationship.
     * 
     * @param item the sale item to add
     */
    public void addItem(SaleItem item) {
        items.add(item);
        item.setSale(this);
    }

    /**
     * Helper method to remove a sale item from this sale.
     * Maintains bidirectional relationship.
     * 
     * @param item the sale item to remove
     */
    public void removeItem(SaleItem item) {
        items.remove(item);
        item.setSale(null);
    }

    /**
     * Helper method to add a return record to this sale.
     * Maintains bidirectional relationship.
     * 
     * @param returnRecord the return record to add
     */
    public void addReturnRecord(ReturnRecord returnRecord) {
        returnRecords.add(returnRecord);
        returnRecord.setSale(this);
    }
}
