package com.trading.stock_simulator.order;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class OrderExecutionEngineTest {
    private final OrderExecutionEngine engine = new OrderExecutionEngine(null, null);

    @Test
    void stopLossShouldExecuteWhenPriceDropsBelowTrigger() {
        Order order = createOrder(OrderType.STOP_LOSS, "60000");
        BigDecimal currentPrice = new BigDecimal("59000");

        boolean result = engine.shouldExecute(order, currentPrice);

        assertTrue(result);
    }

    @Test
    void stopLossShouldExecuteWhenPriceEqualsTrigger() {
        Order order = createOrder(OrderType.STOP_LOSS, "60000");
        BigDecimal currentPrice = new BigDecimal("60000");

        boolean result = engine.shouldExecute(order, currentPrice);

        assertTrue(result);
    }

    @Test
    void stopLossShouldNotExecuteWhenPriceAboveTrigger() {
        Order order = createOrder(OrderType.STOP_LOSS, "60000");
        BigDecimal currentPrice = new BigDecimal("61000");

        boolean result = engine.shouldExecute(order, currentPrice);

        assertFalse(result);
    }

    @Test
    void takeProfitShouldExecuteWhenPriceAboveTrigger() {
        Order order = createOrder(OrderType.TAKE_PROFIT, "60000");
        BigDecimal currentPrice = new BigDecimal("61000");

        boolean result = engine.shouldExecute(order, currentPrice);

        assertTrue(result);
    }

    @Test
    void takeProfitShouldExecuteWhenPriceEqualsTrigger() {
        Order order = createOrder(OrderType.TAKE_PROFIT, "60000");
        BigDecimal currentPrice = new BigDecimal("60000");

        boolean result = engine.shouldExecute(order, currentPrice);

        assertTrue(result);
    }

    @Test
    void takeProfitShouldNotExecuteWhenPriceDropsBelowTrigger() {
        Order order = createOrder(OrderType.TAKE_PROFIT, "60000");
        BigDecimal currentPrice = new BigDecimal("59000");

        boolean result = engine.shouldExecute(order, currentPrice);

        assertFalse(result);
    }

    @Test
    void limitBuyShouldExecuteWhenPriceDropsBelowTrigger() {
        Order order = createOrder(OrderType.LIMIT_BUY, "60000");
        BigDecimal currentPrice = new BigDecimal("59000");

        boolean result = engine.shouldExecute(order, currentPrice);

        assertTrue(result);
    }

    @Test
    void limitBuyShouldNotExecuteWhenPriceAboveTrigger() {
        Order order = createOrder(OrderType.LIMIT_BUY, "60000");
        BigDecimal currentPrice = new BigDecimal("61000");

        boolean result = engine.shouldExecute(order, currentPrice);

        assertFalse(result);
    }



    private Order createOrder(OrderType orderType, String triggerPrice) {
        Order order = new Order();
        order.setOrderType(orderType);
        order.setTriggerPrice(new BigDecimal(triggerPrice));
        return order;
    }
}