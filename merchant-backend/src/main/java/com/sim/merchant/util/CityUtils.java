package com.sim.merchant.util;

/**
 * 城市工具类 — 集中管理城市名称与描述，消除各 Service/Task 中重复的 getCityName() 定义。
 * 2026-06-20 P3: 从 TravelService / TavernService / MarketService / QuestService / CityEventTask 提取。
 */
public final class CityUtils {

    private CityUtils() {}

    public static String getName(Integer cityId) {
        if (cityId == null) return "未知";
        return switch (cityId) {
            case 1 -> "洛阳"; case 2 -> "金陵"; case 3 -> "长安";
            case 4 -> "敦煌"; case 5 -> "楼兰"; default -> "未知";
        };
    }

    public static String getIntro(Integer cityId) {
        if (cityId == null) return "";
        return switch (cityId) {
            case 1 -> "洛阳，中原腹地的千年商都。土地肥沃，盛产粮食，冶铁业发达。";
            case 2 -> "金陵，江南富庶之地。丝绸闻名天下，茶园飘香千里。";
            case 3 -> "长安，帝国西陲军工重镇。铁器锻造冠绝天下，玉石贸易繁荣。";
            case 4 -> "敦煌，丝路明珠。莫高窟壁画闻名，玉石产地、香料集散。";
            case 5 -> "楼兰，西域神秘古国。香料飘香万里，药材珍贵稀有。";
            default -> "";
        };
    }
}
