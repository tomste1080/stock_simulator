package com.trading.stock_simulator.trade;

import com.trading.stock_simulator.asset.Asset;
import com.trading.stock_simulator.asset.AssetRepository;
import com.trading.stock_simulator.exception.NotEnoughAssetException;
import com.trading.stock_simulator.exception.NotEnoughMoneyException;
import com.trading.stock_simulator.holding.Holding;
import com.trading.stock_simulator.holding.HoldingRepository;
import com.trading.stock_simulator.trade.dto.TradeDto;
import com.trading.stock_simulator.transaction.Transaction;
import com.trading.stock_simulator.transaction.TransactionRepository;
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


import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TradeServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private AssetRepository assetRepository;
    @Mock
    private HoldingRepository holdingRepository;
    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TradeService tradeService;

    @Test
    void buyShouldRecalculateAveragePriceWhenAddingToExistingHolding() {
        User user = new User();
        user.setId(1L);
        user.setCashBalance(new BigDecimal("200000"));

        Asset asset = new Asset();
        asset.setId(1L);
        asset.setSymbol("BTC");
        asset.setCurrentPrice(new BigDecimal("70000"));

        Holding holding = new Holding();
        holding.setUser(user);
        holding.setAsset(asset);
        holding.setQuantity(new BigDecimal("1"));
        holding.setAverageBuyPrice(new BigDecimal("60000"));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(assetRepository.findById(1L)).thenReturn(Optional.of(asset));
        when(holdingRepository.findByUser_IdAndAsset_Id(1L, 1L)).thenReturn(Optional.of(holding));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TradeDto tradeDto = new TradeDto();
        tradeDto.setAssetId(1L);
        tradeDto.setQuantity(new BigDecimal("1"));

        tradeService.buy(1L, tradeDto);

        assertThat(holding.getQuantity()).isEqualByComparingTo("2");
        assertThat(holding.getAverageBuyPrice()).isEqualByComparingTo("65000");
        assertThat(user.getCashBalance()).isEqualByComparingTo("130000");
    }

    @Test
    void buyShouldCreatedNewHoldingWhenUserDoesNotOwnAsset() {
        User user = new User();
        user.setId(1L);
        user.setCashBalance(new BigDecimal("200000"));

        Asset asset = new Asset();
        asset.setId(1L);
        asset.setCurrentPrice(new BigDecimal("70000"));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(assetRepository.findById(1L)).thenReturn(Optional.of(asset));
        when(holdingRepository.findByUser_IdAndAsset_Id(1L, 1L)).thenReturn(Optional.empty());
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TradeDto tradeDto = new TradeDto();
        tradeDto.setAssetId(1L);
        tradeDto.setQuantity(new BigDecimal("0.5"));

        tradeService.buy(1L, tradeDto);

        ArgumentCaptor<Holding> captor = ArgumentCaptor.forClass(Holding.class);
        verify(holdingRepository).save(captor.capture());
        Holding savedHolding = captor.getValue();

        assertThat(savedHolding.getQuantity()).isEqualByComparingTo("0.5");
        assertThat(savedHolding.getAverageBuyPrice()).isEqualByComparingTo("70000");
        assertThat(savedHolding.getUser()).isSameAs(user);
        assertThat(savedHolding.getAsset()).isSameAs(asset);
        assertThat(user.getCashBalance()).isEqualByComparingTo("165000");
    }

    @Test
    void buyShouldNotExecuteDueToSmallCashBalance() {
        User user = new User();
        user.setId(1L);
        user.setCashBalance(new BigDecimal("50000"));

        Asset asset = new Asset();
        asset.setId(1L);
        asset.setCurrentPrice(new BigDecimal("70000"));
        asset.setSymbol("BTC");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(assetRepository.findById(1L)).thenReturn(Optional.of(asset));

        TradeDto tradeDto = new TradeDto();
        tradeDto.setAssetId(1L);
        tradeDto.setQuantity(new BigDecimal("1"));

        assertThrows(NotEnoughMoneyException.class, () -> tradeService.buy(1L, tradeDto));
        assertThat(user.getCashBalance()).isEqualByComparingTo("50000");
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void sellPartOfHolding() {
        User user = new User();
        user.setId(1L);
        user.setCashBalance(new BigDecimal("0"));

        Asset asset = new Asset();
        asset.setId(1L);
        asset.setSymbol("BTC");
        asset.setCurrentPrice(new BigDecimal("70000"));

        Holding holding = new Holding();
        holding.setUser(user);
        holding.setAsset(asset);
        holding.setQuantity(new BigDecimal("2"));
        holding.setAverageBuyPrice(new BigDecimal("60000"));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(assetRepository.findById(1L)).thenReturn(Optional.of(asset));
        when(holdingRepository.findByUser_IdAndAsset_Id(1L, 1L)).thenReturn(Optional.of(holding));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TradeDto tradeDto = new TradeDto();
        tradeDto.setAssetId(1L);
        tradeDto.setQuantity(new BigDecimal("0.5"));

        tradeService.sell(1L, tradeDto);

        assertThat(user.getCashBalance()).isEqualByComparingTo("35000");
        assertThat(holding.getQuantity()).isEqualByComparingTo("1.5");
        assertThat(holding.getAverageBuyPrice()).isEqualByComparingTo("60000");
    }

    @Test
    void sellAllOfHolding() {
        User user = new User();
        user.setId(1L);
        user.setCashBalance(new BigDecimal("0"));

        Asset asset = new Asset();
        asset.setId(1L);
        asset.setSymbol("BTC");
        asset.setCurrentPrice(new BigDecimal("70000"));

        Holding holding = new Holding();
        holding.setUser(user);
        holding.setAsset(asset);
        holding.setQuantity(new BigDecimal("1"));
        holding.setAverageBuyPrice(new BigDecimal("60000"));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(assetRepository.findById(1L)).thenReturn(Optional.of(asset));
        when(holdingRepository.findByUser_IdAndAsset_Id(1L, 1L)).thenReturn(Optional.of(holding));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TradeDto tradeDto = new TradeDto();
        tradeDto.setAssetId(1L);
        tradeDto.setQuantity(new BigDecimal("1"));

        tradeService.sell(1L, tradeDto);

        assertThat(user.getCashBalance()).isEqualByComparingTo("70000");
        verify(holdingRepository).delete(holding);
    }

    @Test
    void sellShouldNotExecuteDueToFewHoldingQuantity() {
        User user = new User();
        user.setId(1L);
        user.setCashBalance(new BigDecimal("0"));

        Asset asset = new Asset();
        asset.setId(1L);
        asset.setSymbol("BTC");
        asset.setCurrentPrice(new BigDecimal("70000"));

        Holding holding = new Holding();
        holding.setUser(user);
        holding.setAsset(asset);
        holding.setQuantity(new BigDecimal("1"));
        holding.setAverageBuyPrice(new BigDecimal("60000"));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(assetRepository.findById(1L)).thenReturn(Optional.of(asset));
        when(holdingRepository.findByUser_IdAndAsset_Id(1L, 1L)).thenReturn(Optional.of(holding));

        TradeDto tradeDto = new TradeDto();
        tradeDto.setAssetId(1L);
        tradeDto.setQuantity(new BigDecimal("2"));

        assertThrows(NotEnoughAssetException.class, () -> tradeService.sell(1L, tradeDto));
        verify(transactionRepository, never()).save(any());
        assertThat(user.getCashBalance()).isEqualByComparingTo("0");
        assertThat(holding.getQuantity()).isEqualByComparingTo("1");
    }
}