package com.trading.stock_simulator.price_tick;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PriceTickRepository extends JpaRepository<PriceTick, Long> {

    List<PriceTick> findByAsset_IdAndTimestampAfterOrderByTimestampAsc(Long assetId, LocalDateTime timestampAfter);

    @Modifying
    @Query("delete from PriceTick p WHERE p.timestamp < :before")
    int deleteOlderThan(@Param("before") LocalDateTime before);
}
