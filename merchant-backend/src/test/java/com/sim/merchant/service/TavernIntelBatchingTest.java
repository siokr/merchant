package com.sim.merchant.service;

import com.sim.merchant.domain.CityEvent;
import com.sim.merchant.domain.TavernIntel;
import com.sim.merchant.domain.User;
import com.sim.merchant.mapper.CityEventMapper;
import com.sim.merchant.mapper.CityGoodsPriceMapper;
import com.sim.merchant.mapper.PlayerItemMapper;
import com.sim.merchant.mapper.PlayerPartnerMapper;
import com.sim.merchant.mapper.RouteMapper;
import com.sim.merchant.mapper.TavernIntelMapper;
import com.sim.merchant.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TavernIntelBatchingTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private CityGoodsPriceMapper cityGoodsPriceMapper;
    @Mock
    private CityEventMapper cityEventMapper;
    @Mock
    private RouteMapper routeMapper;
    @Mock
    private PlayerPartnerMapper playerPartnerMapper;
    @Mock
    private PlayerItemMapper playerItemMapper;
    @Mock
    private ReportService reportService;
    @Mock
    private TavernIntelMapper tavernIntelMapper;
    @Mock
    private PriceService priceService;

    @InjectMocks
    private TavernService tavernService;
    @InjectMocks
    private MarketService marketService;

    @Test
    void inquirePriceCountsFreeAllowanceByActionBatchAndReturnsActionMetadata() {
        User user = buildUser(new BigDecimal("100.00"), 5, 1);
        when(userMapper.findUserById(1)).thenReturn(user);
        when(tavernIntelMapper.countTodayFreeInquiryBatchesByUserId(eq(1), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(1);
        mockMarketData();

        Map<String, Object> result = tavernService.inquirePrice(1);

        assertTrue((Boolean) result.get("isFree"));
        assertEquals(2, result.get("freeUsed"));
        assertEquals(2, result.get("freeLimit"));
        assertEquals(0, result.get("remainingFree"));
        assertEquals("free", result.get("sourceType"));
        assertNotNull(result.get("batchId"));
        assertEquals(0, ((BigDecimal) result.get("balance")).compareTo(new BigDecimal("100.00")));
        verify(userMapper, never()).updateUser(any(User.class));

        ArgumentCaptor<TavernIntel> captor = ArgumentCaptor.forClass(TavernIntel.class);
        verify(tavernIntelMapper, atLeastOnce()).insert(captor.capture());
        List<TavernIntel> inserted = captor.getAllValues();
        assertFalse(inserted.isEmpty());
        for (TavernIntel intel : inserted) {
            assertEquals(result.get("batchId"), intel.getBatchId());
            assertEquals("free", intel.getSourceType());
        }
    }

    @Test
    void inquirePriceDeepReturnsBatchMetadataWithoutConsumingFreeInquiryAllowance() {
        User user = buildUser(new BigDecimal("100.00"), 5, 1);
        when(userMapper.findUserById(1)).thenReturn(user);
        when(tavernIntelMapper.countTodayFreeInquiryBatchesByUserId(eq(1), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(1);
        when(cityGoodsPriceMapper.findGoodsByCity(2)).thenReturn(List.of(
                goodsRow(1, "大米", "22.00", "28.00"),
                goodsRow(2, "丝绸", "40.00", "48.00")
        ));

        Map<String, Object> result = tavernService.inquirePriceDeep(1, 2);

        assertEquals("deep", result.get("sourceType"));
        assertNotNull(result.get("batchId"));
        assertEquals(1, result.get("remainingFree"));
        assertEquals(0, ((BigDecimal) result.get("balance")).compareTo(new BigDecimal("80.00")));

        ArgumentCaptor<TavernIntel> captor = ArgumentCaptor.forClass(TavernIntel.class);
        verify(tavernIntelMapper, atLeastOnce()).insert(captor.capture());
        List<TavernIntel> inserted = captor.getAllValues();
        assertEquals(2, inserted.size());
        for (TavernIntel intel : inserted) {
            assertEquals(result.get("batchId"), intel.getBatchId());
            assertEquals("deep", intel.getSourceType());
        }
    }

    @Test
    void inquirePriceChargesAfterFreeBatchLimitIsReached() {
        User user = buildUser(new BigDecimal("100.00"), 5, 1);
        when(userMapper.findUserById(1)).thenReturn(user);
        when(tavernIntelMapper.countTodayFreeInquiryBatchesByUserId(eq(1), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(2);
        mockMarketData();

        Map<String, Object> result = tavernService.inquirePrice(1);

        assertFalse((Boolean) result.get("isFree"));
        assertEquals(2, result.get("freeUsed"));
        assertEquals(0, result.get("remainingFree"));
        assertEquals("paid", result.get("sourceType"));
        assertEquals(0, ((BigDecimal) result.get("balance")).compareTo(new BigDecimal("90.00")));

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateUser(userCaptor.capture());
        assertEquals(0, userCaptor.getValue().getMoney().compareTo(new BigDecimal("90.00")));

        ArgumentCaptor<TavernIntel> intelCaptor = ArgumentCaptor.forClass(TavernIntel.class);
        verify(tavernIntelMapper, atLeastOnce()).insert(intelCaptor.capture());
        for (TavernIntel intel : intelCaptor.getAllValues()) {
            assertEquals("paid", intel.getSourceType());
        }
    }

    @Test
    void getIntelSummaryGroupsTavernIntelByBatchAndReturnsStructuredEvents() {
        User user = buildUser(new BigDecimal("100.00"), 5, 1);
        when(userMapper.findUserById(1)).thenReturn(user);
        when(priceService.getShopPrices(1, 1)).thenReturn(List.of(goodsRow(1, "大米", "18.00", "24.00")));

        LocalDateTime firstExpiry = LocalDateTime.now().plusMinutes(25);
        LocalDateTime secondExpiry = LocalDateTime.now().plusMinutes(15);
        when(tavernIntelMapper.findValidByUserId(1)).thenReturn(List.of(
                intelRow(101, "batch-free", "free", 2, "金陵", 1, "大米", "20.00", "30.00", "exact", firstExpiry),
                intelRow(102, "batch-free", "free", 3, "长安", 2, "丝绸", "45.00", "52.00", "approximate", firstExpiry),
                intelRow(103, "batch-deep", "deep", 2, "金陵", 3, "茶叶", "31.00", "39.00", "exact", secondExpiry)
        ));

        CityEvent cityWideEvent = new CityEvent();
        cityWideEvent.setId(1);
        cityWideEvent.setCityId(2);
        cityWideEvent.setCityName("金陵");
        cityWideEvent.setEventType("节日");
        cityWideEvent.setGoodsId(null);
        cityWideEvent.setGoodsName(null);
        cityWideEvent.setCityWideImpact(true);
        cityWideEvent.setEffectDesc("金陵节庆，全城货价走高");
        cityWideEvent.setPriceMultiplier(new BigDecimal("1.10"));

        CityEvent goodsEvent = new CityEvent();
        goodsEvent.setId(2);
        goodsEvent.setCityId(3);
        goodsEvent.setCityName("长安");
        goodsEvent.setEventType("丰收");
        goodsEvent.setGoodsId(2);
        goodsEvent.setGoodsName("丝绸");
        goodsEvent.setCityWideImpact(false);
        goodsEvent.setEffectDesc("长安丝绸丰收，价格回落");
        goodsEvent.setPriceMultiplier(new BigDecimal("0.90"));
        when(cityEventMapper.findAllActive()).thenReturn(List.of(cityWideEvent, goodsEvent));

        Map<String, Object> result = marketService.getIntelSummary(1);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tavernIntel = (List<Map<String, Object>>) result.get("tavernIntel");
        assertEquals(2, tavernIntel.size());

        Map<String, Object> freeBatch = tavernIntel.get(0);
        assertEquals("batch-free", freeBatch.get("batchId"));
        assertEquals("free", freeBatch.get("sourceType"));
        assertTrue(((Number) freeBatch.get("expiresInMinutes")).longValue() > 0);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> freeCities = (List<Map<String, Object>>) freeBatch.get("cities");
        assertEquals(2, freeCities.size());
        assertEquals(2, freeCities.get(0).get("cityId"));
        assertEquals("金陵", freeCities.get(0).get("cityName"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> firstFreeGoods = (List<Map<String, Object>>) freeCities.get(0).get("goods");
        assertEquals(1, firstFreeGoods.size());
        assertEquals("大米", firstFreeGoods.get(0).get("goodsName"));
        assertEquals(3, freeCities.get(1).get("cityId"));
        assertEquals("长安", freeCities.get(1).get("cityName"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> secondFreeGoods = (List<Map<String, Object>>) freeCities.get(1).get("goods");
        assertEquals(1, secondFreeGoods.size());
        assertEquals("丝绸", secondFreeGoods.get(0).get("goodsName"));

        Map<String, Object> deepBatch = tavernIntel.get(1);
        assertEquals("batch-deep", deepBatch.get("batchId"));
        assertEquals("deep", deepBatch.get("sourceType"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> deepCities = (List<Map<String, Object>>) deepBatch.get("cities");
        assertEquals(1, deepCities.size());
        assertEquals(2, deepCities.get(0).get("cityId"));
        assertEquals("金陵", deepCities.get(0).get("cityName"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> deepGoods = (List<Map<String, Object>>) deepCities.get(0).get("goods");
        assertEquals(1, deepGoods.size());
        assertEquals("茶叶", deepGoods.get(0).get("goodsName"));

        @SuppressWarnings("unchecked")
        List<CityEvent> activeEvents = (List<CityEvent>) result.get("activeEvents");
        assertEquals(2, activeEvents.size());
        assertEquals("金陵", activeEvents.get(0).getCityName());
        assertNull(activeEvents.get(0).getGoodsName());
        assertTrue(activeEvents.get(0).getCityWideImpact());
        assertEquals("丝绸", activeEvents.get(1).getGoodsName());
        assertFalse(activeEvents.get(1).getCityWideImpact());
    }

    private User buildUser(BigDecimal money, Integer perception, Integer currentCityId) {
        User user = new User();
        user.setId(1);
        user.setMoney(money);
        user.setPerception(perception);
        user.setCurrentCityId(currentCityId);
        return user;
    }

    private void mockMarketData() {
        when(cityGoodsPriceMapper.findGoodsByCity(any(Integer.class))).thenAnswer(invocation -> {
            Integer cityId = invocation.getArgument(0);
            if (cityId == 1) {
                return List.of(goodsRow(1, "大米", "18.00", "24.00"));
            }
            return new ArrayList<>(List.of(
                    goodsRow(1, "大米", "20.00", "30.00")
            ));
        });
    }

    private Map<String, Object> goodsRow(int goodsId, String goodsName, String buyPrice, String sellPrice) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("goodsId", goodsId);
        row.put("goodsName", goodsName);
        row.put("buy_price", new BigDecimal(buyPrice));
        row.put("sell_price", new BigDecimal(sellPrice));
        return row;
    }

    private Map<String, Object> intelRow(int id, String batchId, String sourceType, int cityId, String cityName,
                                         int goodsId, String goodsName, String buyPrice, String sellPrice,
                                         String reliability, LocalDateTime expiresAt) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("batchId", batchId);
        row.put("sourceType", sourceType);
        row.put("cityId", cityId);
        row.put("city_name", cityName);
        row.put("goodsId", goodsId);
        row.put("goods_name", goodsName);
        row.put("buyPrice", new BigDecimal(buyPrice));
        row.put("sellPrice", new BigDecimal(sellPrice));
        row.put("reliability", reliability);
        row.put("expiresAt", Timestamp.valueOf(expiresAt));
        return row;
    }
}
