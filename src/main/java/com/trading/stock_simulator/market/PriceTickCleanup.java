package com.trading.stock_simulator.market;

import com.trading.stock_simulator.price_tick.PriceTickRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Component
public class PriceTickCleanup {
    private final PriceTickRepository priceTickRepository;

    @Value("${app.ticks.retention-hours}")
    private long retentionHours;

    public PriceTickCleanup(PriceTickRepository priceTickRepository) {
        this.priceTickRepository = priceTickRepository;
    }

    @Scheduled(fixedRateString = "${app.ticks.cleanup-interval-ms}")
    @Transactional
    void cleanup() {
        LocalDateTime before = LocalDateTime.now().minusHours(retentionHours);
        int deleted = priceTickRepository.deleteOlderThan(before);
        log.info("Deleted {} price ticks older than {}", deleted, before);
    }
}
