package com.trading.stock_simulator.order;

import com.trading.stock_simulator.asset.Asset;
import com.trading.stock_simulator.asset.AssetRepository;
import com.trading.stock_simulator.exception.NotEnoughAssetException;
import com.trading.stock_simulator.exception.NotEnoughMoneyException;
import com.trading.stock_simulator.holding.Holding;
import com.trading.stock_simulator.holding.HoldingRepository;
import com.trading.stock_simulator.order.dto.CreateOrderDto;
import com.trading.stock_simulator.user.User;
import com.trading.stock_simulator.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AssetRepository assetRepository;
    @Mock
    private HoldingRepository holdingRepository;

    @InjectMocks
    private OrderService orderService;

    @Test
    void createOrderShouldThrowWhenQuantityExceedsHolding() {
        User user = new User();
        user.setId(1L);
        user.setCashBalance(new BigDecimal("100000"));

        Asset asset = new Asset();
        asset.setId(1L);
        asset.setSymbol("BTC");
        asset.setCurrentPrice(new BigDecimal("60000"));

        Holding holding = new Holding();
        holding.setId(1L);
        holding.setQuantity(new BigDecimal("2"));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(assetRepository.findById(1L)).thenReturn(Optional.of(asset));
        when(holdingRepository.findByUser_IdAndAsset_Id(1L, 1L)).thenReturn(Optional.of(holding));

        CreateOrderDto createOrderDto = new CreateOrderDto();
        createOrderDto.setAssetId(1L);
        createOrderDto.setOrderType(OrderType.STOP_LOSS);
        createOrderDto.setQuantity(new BigDecimal("3"));

        assertThrows(NotEnoughAssetException.class, () -> orderService.createOrder(1L, createOrderDto));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrderShouldThrowWhenUserDoesNotHaveHolding() {
        User user = new User();
        user.setId(1L);
        user.setCashBalance(new BigDecimal("100000"));

        Asset asset = new Asset();
        asset.setId(1L);
        asset.setSymbol("BTC");
        asset.setCurrentPrice(new BigDecimal("60000"));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(assetRepository.findById(1L)).thenReturn(Optional.of(asset));
        when(holdingRepository.findByUser_IdAndAsset_Id(1L, 1L)).thenReturn(Optional.empty());

        CreateOrderDto createOrderDto = new CreateOrderDto();
        createOrderDto.setAssetId(1L);
        createOrderDto.setOrderType(OrderType.STOP_LOSS);
        createOrderDto.setQuantity(new BigDecimal("2"));

        assertThrows(NotEnoughAssetException.class, () -> orderService.createOrder(1L, createOrderDto));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrderShouldThrowWhenUserDoesNotHaveMoneyToBuy() {
        User user = new User();
        user.setId(1L);
        user.setCashBalance(new BigDecimal("100000"));

        Asset asset = new Asset();
        asset.setId(1L);
        asset.setSymbol("BTC");
        asset.setCurrentPrice(new BigDecimal("60000"));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(assetRepository.findById(1L)).thenReturn(Optional.of(asset));

        CreateOrderDto createOrderDto = new CreateOrderDto();
        createOrderDto.setAssetId(1L);
        createOrderDto.setOrderType(OrderType.LIMIT_BUY);
        createOrderDto.setQuantity(new BigDecimal("3"));
        createOrderDto.setTriggerPrice(new BigDecimal("59000"));

        assertThrows(NotEnoughMoneyException.class, () -> orderService.createOrder(1L, createOrderDto));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrderShouldSaveActiveOrderWhenValid() {
        User user = new User();
        user.setId(1L);
        user.setCashBalance(new BigDecimal("100000"));

        Asset asset = new Asset();
        asset.setId(1L);
        asset.setSymbol("BTC");
        asset.setCurrentPrice(new BigDecimal("60000"));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(assetRepository.findById(1L)).thenReturn(Optional.of(asset));

        CreateOrderDto createOrderDto = new CreateOrderDto();
        createOrderDto.setAssetId(1L);
        createOrderDto.setOrderType(OrderType.LIMIT_BUY);
        createOrderDto.setQuantity(new BigDecimal("1"));
        createOrderDto.setTriggerPrice(new BigDecimal("61000"));

        orderService.createOrder(1L, createOrderDto);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        Order savedOrder = captor.getValue();

        assertThat(savedOrder.getOrderStatus()).isEqualTo(OrderStatus.ACTIVE);
        assertThat(savedOrder.getUser()).isSameAs(user);
        assertThat(savedOrder.getAsset()).isSameAs(asset);
    }
}