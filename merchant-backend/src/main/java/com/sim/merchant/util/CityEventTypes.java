package com.sim.merchant.util;

import java.util.Map;

/**
 * 城市事件类型的字典。
 *
 * <p>数据库 {@code city_event.event_type} 存的是英文代码（festival / famine / ...），
 * 整改前前端直接把代码原样显示成「famine」。这里统一定义中文名称，
 * 由 {@code MarketService} 在返回前附加到 {@code CityEvent.typeLabel}。</p>
 */
public final class CityEventTypes {

    public static final String FESTIVAL = "festival";
    public static final String FAMINE = "famine";
    public static final String BLOCKADE = "blockade";
    public static final String BOOM = "boom";
    public static final String BANDIT_RAID = "bandit_raid";
    public static final String OVERFLOW = "overflow";

    private static final Map<String, String> LABELS = Map.of(
        FESTIVAL, "节日庆典",
        FAMINE, "欠收",
        BLOCKADE, "商路封锁",
        BOOM, "经济繁荣",
        BANDIT_RAID, "山贼袭扰",
        OVERFLOW, "商品过剩"
    );

    private CityEventTypes() {
    }

    /** 未知代码原样返回，便于发现数据里出现的新类型。 */
    public static String label(String code) {
        if (code == null || code.isBlank()) {
            return "城市事件";
        }
        return LABELS.getOrDefault(code, code);
    }
}
