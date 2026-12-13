package com.sim.merchant.service;

import com.sim.merchant.domain.CityEvent;
import com.sim.merchant.mapper.CityEventMapper;
import com.sim.merchant.mapper.CityGoodsPriceMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PriceServiceDeterministicTest {

    @Mock
    private CityGoodsPriceMapper cityGoodsPriceMapper;

    @Mock
    private CityEventMapper cityEventMapper;

    @InjectMocks
    private PriceService priceService;

    @Test
    void getShopPricesReturnsStablePricesWithinCurrentBucket() {
        setCurrentTimeMillis(priceService, 600_000L);
        when(cityGoodsPriceMapper.findGoodsByCity(1)).thenAnswer(invocation -> List.of(
                goodsRow(1, "大米", "100.00", "80.00", 50, 100)
        ));
        when(cityEventMapper.findActiveByCity(1)).thenReturn(List.of());

        Map<String, Object> first = priceService.getShopPrices(7, 1).get(0);
        Map<String, Object> second = priceService.getShopPrices(7, 1).get(0);

        assertEquals(first.get("buy_price"), second.get("buy_price"));
        assertEquals(first.get("sell_price"), second.get("sell_price"));
        assertEquals(priceExplanation(first).get("snapshotTime"), priceExplanation(second).get("snapshotTime"));
        assertEquals(priceExplanation(first).get("priceVersion"), priceExplanation(second).get("priceVersion"));
    }

    @Test
    void getShopPricesCanChangeVersionAndPriceAcrossBucketsWithoutUsingWallClock() {
        when(cityGoodsPriceMapper.findGoodsByCity(1)).thenAnswer(invocation -> List.of(
                goodsRow(1, "大米", "100.00", "80.00", 50, 100)
        ));
        when(cityEventMapper.findActiveByCity(1)).thenReturn(List.of());

        setCurrentTimeMillis(priceService, 600_000L);
        Map<String, Object> firstBucket = priceService.getShopPrices(7, 1).get(0);

        setCurrentTimeMillis(priceService, 900_000L);
        Map<String, Object> secondBucket = priceService.getShopPrices(7, 1).get(0);

        assertNotEquals(priceExplanation(firstBucket).get("priceVersion"), priceExplanation(secondBucket).get("priceVersion"));
        assertNotEquals(priceExplanation(firstBucket).get("snapshotTime"), priceExplanation(secondBucket).get("snapshotTime"));
        assertNotEquals(firstBucket.get("buy_price"), secondBucket.get("buy_price"));
    }

    @Test
    void getShopPricesAddsExplanationAndKeepsExistingSignals() {
        setCurrentTimeMillis(priceService, 600_000L);
        when(cityGoodsPriceMapper.findGoodsByCity(1)).thenAnswer(invocation -> List.of(
                goodsRow(1, "大米", "100.00", "90.00", 10, 100)
        ));
        when(cityEventMapper.findActiveByCity(1)).thenReturn(List.of(cityEvent(1, "节日", "节庆推高粮价", "1.10")));

        priceService.recordBuy(7, 1, 1);
        priceService.recordBuy(7, 1, 1);
        priceService.recordSell(7, 1, 1);
        priceService.recordSell(7, 1, 1);

        Map<String, Object> goods = priceService.getShopPrices(7, 1).get(0);

        assertEquals(Boolean.TRUE, goods.get("isSpecialty"));
        assertNotNull(goods.get("cityEvent"));
        assertNotNull(goods.get("priceTrend"));

        Map<String, Object> explanation = priceExplanation(goods);
        assertNotNull(explanation.get("snapshotTime"));
        assertNotNull(explanation.get("priceVersion"));
        assertEquals("HIGH", explanation.get("scarcityLevel"));
        assertEquals(1800, explanation.get("scarcityBasisPoints"));
        assertEquals(2500, explanation.get("specialtyDiscountBasisPoints"));
        assertEquals(200, explanation.get("buyDecayBasisPoints"));
        assertEquals(-300, explanation.get("sellDecayBasisPoints"));
        assertEquals("1.10", String.valueOf(explanation.get("eventMultiplier")));
        assertNotNull(explanation.get("bucketOffsetBasisPoints"));
        assertTrue(String.valueOf(explanation.get("priceVersion")).contains("city-1-goods-1"));
    }

    /**
     * 不变量：成交价必须等于货架展示价。
     *
     * <p>整改前 getBuyPrice() 是另一套独立实现，遗漏了特产折扣与连续交易衰减，
     * 导致「显示 13.43、实际扣 17.86」。此用例锁定两者必须一致。</p>
     */
    @Test
    void chargePriceEqualsDisplayedPriceIncludingSpecialtyDiscountAndDecay() {
        setCurrentTimeMillis(priceService, 600_000L);
        when(cityGoodsPriceMapper.findGoodsByCity(1)).thenAnswer(invocation -> List.of(
                goodsRow(1, "大米", "100.00", "80.00", 50, 100)
        ));
        when(cityEventMapper.findActiveByCity(1)).thenReturn(List.of());

        // 洛阳的大米是特产，且该玩家已有两次连续买入记录（+2% 衰减）
        priceService.recordBuy(7, 1, 1);
        priceService.recordBuy(7, 1, 1);

        BigDecimal displayed = (BigDecimal) priceService.getShopPrices(7, 1).get(0).get("buy_price");
        BigDecimal charged = priceService.getBuyPrice(7, 1, 1);

        assertEquals(0, displayed.compareTo(charged), "成交价必须等于货架展示价");

        // 没有用户上下文时不应计入个人连续交易衰减
        BigDecimal withoutUser = priceService.getBuyPrice(1, 1);
        assertTrue(withoutUser.compareTo(charged) < 0, "无 userId 时不应叠加买入衰减");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> priceExplanation(Map<String, Object> goods) {
        return (Map<String, Object>) goods.get("priceExplanation");
    }

    private Map<String, Object> goodsRow(int goodsId, String goodsName, String buyPrice, String sellPrice,
                                         int supply, int maxSupply) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("goodsId", goodsId);
        row.put("goodsName", goodsName);
        row.put("buy_price", new BigDecimal(buyPrice));
        row.put("sell_price", new BigDecimal(sellPrice));
        row.put("supply", supply);
        row.put("maxSupply", maxSupply);
        return row;
    }

    private CityEvent cityEvent(int goodsId, String type, String desc, String multiplier) {
        CityEvent event = new CityEvent();
        event.setGoodsId(goodsId);
        event.setEventType(type);
        event.setEffectDesc(desc);
        event.setPriceMultiplier(new BigDecimal(multiplier));
        return event;
    }

    private void setCurrentTimeMillis(PriceService service, long currentTimeMillis) {
        try {
            Field field = PriceService.class.getDeclaredField("currentTimeMillisSupplier");
            field.setAccessible(true);
            field.set(service, (LongSupplier) () -> currentTimeMillis);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
