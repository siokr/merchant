package com.sim.merchant.task;

import com.sim.merchant.util.CityEventTypes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 城市动态事件调度：每30分钟有30%概率在随机城市触发事件
 * 事件持续30-60分钟，影响特定商品价格 ±20%~50%
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class CityEventTask {

    private final JdbcTemplate jdbcTemplate;
    private final Random random = new Random();

    // 城市事件模板（中文名称见 CityEventTypes.label，不再在这里重复维护）
    private static final List<Map<String, Object>> EVENT_TYPES = List.of(
        Map.of("type", CityEventTypes.FESTIVAL, "descTpl", "{city}举办盛大节日，{goods}需求激增！",
               "multMin", 1.30, "multMax", 1.50),
        Map.of("type", CityEventTypes.FAMINE, "descTpl", "{city}今年收成不好，{goods}价格飞涨。",
               "multMin", 1.20, "multMax", 1.35),
        Map.of("type", CityEventTypes.BLOCKADE, "descTpl", "{city}商路被封锁，{goods}供应短缺！",
               "multMin", 0.65, "multMax", 0.80),
        Map.of("type", CityEventTypes.BOOM, "descTpl", "{city}经济繁荣，{goods}价格全线走高。",
               "multMin", 1.15, "multMax", 1.30),
        Map.of("type", CityEventTypes.BANDIT_RAID, "descTpl", "山贼袭扰{city}周边，铁器、武器急需！",
               "multMin", 1.25, "multMax", 1.40),
        Map.of("type", CityEventTypes.OVERFLOW, "descTpl", "{city}{goods}大量到货，价格大跳水！",
               "multMin", 0.70, "multMax", 0.85)
    );

    @Scheduled(fixedRate = 30 * 60 * 1000) // 每30分钟
    public void triggerCityEvent() {
        try {
            // 30% 概率触发
            if (random.nextDouble() > 0.30) return;

            // 清理过期事件
            jdbcTemplate.update("DELETE FROM city_event WHERE end_time < NOW()");

            // 检查当前活跃事件数（最多3个同时存在）
            Integer activeCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM city_event WHERE end_time > NOW()", Integer.class
            );
            if (activeCount != null && activeCount >= 3) return;

            // 随机选城市
            int cityId = random.nextInt(5) + 1;
            String cityName = getCityName(cityId);

            // 随机选事件类型
            Map<String, Object> eventType = EVENT_TYPES.get(random.nextInt(EVENT_TYPES.size()));

            // 随机选该城市的一个商品
            List<Map<String, Object>> goods = jdbcTemplate.queryForList(
                "SELECT goods_id, g.name FROM city_goods_price cgp " +
                "JOIN goods g ON cgp.goods_id = g.id WHERE cgp.city_id = ?", cityId
            );
            if (goods.isEmpty()) return;
            Map<String, Object> picked = goods.get(random.nextInt(goods.size()));
            String goodsName = (String) picked.get("name");
            Integer goodsId = ((Number) picked.get("goods_id")).intValue();

            // 随机价格倍率
            double multMin = (Double) eventType.get("multMin");
            double multMax = (Double) eventType.get("multMax");
            double multiplier = multMin + random.nextDouble() * (multMax - multMin);

            // 生成描述
            String desc = ((String) eventType.get("descTpl"))
                .replace("{city}", cityName)
                .replace("{goods}", goodsName);

            // 持续时间 30-60 分钟
            int durationMin = 30 + random.nextInt(31);
            LocalDateTime endTime = LocalDateTime.now().plusMinutes(durationMin);

            jdbcTemplate.update(
                "INSERT INTO city_event (city_id, event_type, goods_id, effect_desc, price_multiplier, start_time, end_time) " +
                "VALUES (?, ?, ?, ?, ?, NOW(), ?)",
                cityId, eventType.get("type"), goodsId, desc,
                BigDecimal.valueOf(multiplier), endTime
            );

            log.info("城市事件触发: {} — {} (x{}) 持续{}分钟", cityName, desc, String.format("%.2f", multiplier), durationMin);
        } catch (Exception e) {
            log.warn("城市事件触发失败: {}", e.getMessage());
        }
    }

    // 2026-06-20 P3: 移至 CityUtils
    private String getCityName(int id) { return com.sim.merchant.util.CityUtils.getName(id); }
}
