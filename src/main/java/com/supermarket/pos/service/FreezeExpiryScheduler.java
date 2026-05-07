package com.supermarket.pos.service;

import com.supermarket.pos.entity.Sale;
import com.supermarket.pos.enums.SaleStatus;
import com.supermarket.pos.repository.SaleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Scheduler that automatically cancels frozen sales that have exceeded their timeout period.
 * 
 * Frozen sales are temporarily suspended transactions that should be resumed within a
 * configurable timeout period. This scheduler runs periodically to identify and cancel
 * any frozen sales that have expired, preventing them from remaining in the system indefinitely.
 */
@Component
public class FreezeExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(FreezeExpiryScheduler.class);

    private final SaleRepository saleRepository;
    private final int freezeTimeoutMinutes;

    public FreezeExpiryScheduler(
            SaleRepository saleRepository,
            @Value("${pos.sale.freeze-timeout-minutes:120}") int freezeTimeoutMinutes) {
        this.saleRepository = saleRepository;
        this.freezeTimeoutMinutes = freezeTimeoutMinutes;
    }

    /**
     * Scheduled task that runs periodically to cancel expired frozen sales.
     * 
     * Queries for all FROZEN sales where frozenAt timestamp is older than the configured
     * timeout period and transitions them to CANCELLED status.
     */
    @Scheduled(fixedRateString = "${pos.sale.freeze-check-interval-ms:60000}")
    public void expireFrozenSales() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(freezeTimeoutMinutes);
        List<Sale> expiredSales = saleRepository.findByStatusAndFrozenAtBefore(SaleStatus.FROZEN, cutoff);

        if (expiredSales.isEmpty()) {
            return;
        }

        log.info("Found {} expired frozen sales to cancel", expiredSales.size());

        for (Sale sale : expiredSales) {
            sale.setStatus(SaleStatus.CANCELLED);
            saleRepository.save(sale);
            log.debug("Cancelled expired frozen sale with id {}", sale.getId());
        }

        log.info("Successfully cancelled {} expired frozen sales", expiredSales.size());
    }
}
