package com.trading.stock_simulator.order;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findOrdersByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<Order> findByIdAndUser_Id(Long id, Long userId);

    List<Order> findByOrderStatus(OrderStatus orderStatus);

    List<Order> findByUser_IdAndAsset_IdAndOrderStatusAndOrderTypeIn(
            Long userId, Long assetId, OrderStatus orderStatus, List<OrderType> orderTypes
    );
}
