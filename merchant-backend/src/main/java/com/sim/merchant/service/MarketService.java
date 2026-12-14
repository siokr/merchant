package com.sim.merchant.service;

import com.sim.merchant.domain.User;
import com.sim.merchant.util.CityEventTypes;
import com.sim.merchant.mapper.CityEventMapper;
import com.sim.merchant.mapper.CityGoodsPriceMapper;
import com.sim.merchant.mapper.TavernIntelMapper;
import com.sim.merchant.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketService {

    private final CityGoodsPriceMapper cityGoodsPriceMapper;
    private final TavernIntelMapper tavernIntelMapper;
    private final CityEventMapper cityEventMapper;
    private final UserMapper userMapper;
    private final PriceService priceService;

    /**
     * 获取情报摘要：当前城市实时价格 + 有效酒馆情报 + 活跃事件
     * 替代原来的全市场概览
     */
    public Map<String, Object> getIntelSummary(Integer userId) {
        User user = userMapper.findUserById(userId);
        Integer currentCityId = user.getCurrentCityId();
        LocalDateTime now = LocalDateTime.now();

        // 1. 当前城市实时价格（走 PriceService 统一定价）
        List<Map<String, Object>> currentCityGoods = priceService.getShopPrices(userId, currentCityId);
        Map<String, Object> currentCity = new LinkedHashMap<>();
        currentCity.put("cityId", currentCityId);
        currentCity.put("cityName", getCityName(currentCityId));
        currentCity.put("region", getRegion(currentCityId));
        currentCity.put("goods", currentCityGoods);

        // 2. 有效酒馆情报（未过期）
        List<Map<String, Object>> intelRows = tavernIntelMapper.findValidByUserId(userId);
        List<Map<String, Object>> intelBatches = new ArrayList<>();
        Map<String, Map<String, Object>> batchMap = new LinkedHashMap<>();
        Map<String, Map<Integer, Map<String, Object>>> batchCityMap = new HashMap<>();
        for (var row : intelRows) {
            String batchId = row.get("batchId") != null
                    ? String.valueOf(row.get("batchId"))
                    : "legacy-" + row.get("id");
            Map<String, Object> batch = batchMap.computeIfAbsent(batchId, key -> {
                Map<String, Object> value = new LinkedHashMap<>();
                value.put("batchId", batchId);
                value.put("sourceType", row.get("sourceType"));
                value.put("cities", new ArrayList<Map<String, Object>>());
                intelBatches.add(value);
                return value;
            });

            Integer cityId = ((Number) row.get("cityId")).intValue();
            Map<Integer, Map<String, Object>> cityMap = batchCityMap.computeIfAbsent(batchId, key -> new LinkedHashMap<>());
            Map<String, Object> city = cityMap.computeIfAbsent(cityId, key -> {
                Map<String, Object> value = new LinkedHashMap<>();
                value.put("cityId", cityId);
                value.put("cityName", row.get("city_name"));
                value.put("goods", new ArrayList<Map<String, Object>>());
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> cities = (List<Map<String, Object>>) batch.get("cities");
                cities.add(value);
                return value;
            });
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> goods = (List<Map<String, Object>>) city.get("goods");
            Map<String, Object> g = new LinkedHashMap<>();
            g.put("goodsId", row.get("goodsId"));
            g.put("goodsName", row.get("goods_name"));
            g.put("buyPrice", row.get("buyPrice"));
            g.put("sellPrice", row.get("sellPrice"));
            g.put("reliability", row.get("reliability"));
            LocalDateTime expiresAt = toLocalDateTime(row.get("expiresAt"));
            g.put("expiresAt", expiresAt);
            g.put("isExpired", expiresAt.isBefore(now));
            goods.add(g);

            updateEarliestExpiry(city, expiresAt);
            updateEarliestExpiry(batch, expiresAt);
        }

        for (var batch : intelBatches) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> cities = (List<Map<String, Object>>) batch.get("cities");
            for (var city : cities) {
                finalizeExpiry(city, now);
            }
            finalizeExpiry(batch, now);
        }

        // 3. 活跃事件
        var activeEvents = cityEventMapper.findAllActive();
        // 数据库存的是英文代码，返回前补上中文名称，避免前端直接显示 "famine"
        for (var event : activeEvents) {
            event.setTypeLabel(CityEventTypes.label(event.getEventType()));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("currentCity", currentCity);
        result.put("tavernIntel", intelBatches);
        result.put("activeEvents", activeEvents);
        return result;
    }

    private LocalDateTime toLocalDateTime(Object value) {
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        throw new IllegalArgumentException("Unsupported expiresAt type: " + value);
    }

    private void updateEarliestExpiry(Map<String, Object> target, LocalDateTime expiresAt) {
        LocalDateTime current = (LocalDateTime) target.get("expiresAt");
        if (current == null || expiresAt.isBefore(current)) {
            target.put("expiresAt", expiresAt);
        }
    }

    private void finalizeExpiry(Map<String, Object> target, LocalDateTime now) {
        LocalDateTime expiresAt = (LocalDateTime) target.get("expiresAt");
        if (expiresAt == null) {
            return;
        }
        long minutesLeft = java.time.Duration.between(now, expiresAt).toMinutes();
        target.put("expiresInMinutes", Math.max(0, minutesLeft));
    }

    // 2026-06-20 P3: 移至 CityUtils
    private String getCityName(Integer cityId) { return com.sim.merchant.util.CityUtils.getName(cityId); }

    private String getRegion(Integer cityId) {
        return switch (cityId) {
            case 1, 3 -> "中原"; case 2 -> "江南";
            case 4 -> "塞北"; case 5 -> "西域"; default -> "";
        };
    }
}
