package com.sim.merchant;

import com.sim.merchant.service.EffectCalculator;
import com.sim.merchant.util.CityUtils;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MerchantApplicationTests {

    @Autowired
    private EffectCalculator effectCalculator;

    @Test
    void contextLoads() {
    }

    // ===== CityUtils 测试 =====

    @Test
    void cityNameLookup() {
        assertEquals("洛阳", CityUtils.getName(1));
        assertEquals("金陵", CityUtils.getName(2));
        assertEquals("长安", CityUtils.getName(3));
        assertEquals("敦煌", CityUtils.getName(4));
        assertEquals("楼兰", CityUtils.getName(5));
        assertEquals("未知", CityUtils.getName(null));
        assertEquals("未知", CityUtils.getName(99));
    }

    @Test
    void cityIntroLookup() {
        assertTrue(CityUtils.getIntro(1).contains("洛阳"));
        assertTrue(CityUtils.getIntro(2).contains("金陵"));
        assertEquals("", CityUtils.getIntro(null));
        assertEquals("", CityUtils.getIntro(99));
    }

    // ===== EffectCalculator 测试 =====

    @Test
    void effectCalculatorSimpleMoneyGain() {
        String formula = "{\"money_gain\":\"50 + luck * 10\"}";
        Map<String, Object> vars = Map.of("luck", 5, "dangerRate", 0.3, "distance", 400);
        Map<String, Object> result = effectCalculator.calculate(formula, vars);
        assertNotNull(result);
        assertTrue(result.containsKey("money_gain"));
        // money_gain 应为 100（SpEL 返回 100.0 Double，转 BigDecimal 后按数值比较）
        assertEquals(0, new BigDecimal("100").compareTo(toBigDecimal(result.get("money_gain"))));
    }

    @Test
    void effectCalculatorStaminaCost() {
        String formula = "{\"stamina_cost\":\"2 + dangerRate * 3\"}";
        Map<String, Object> vars = Map.of("dangerRate", 0.4);
        Map<String, Object> result = effectCalculator.calculate(formula, vars);
        assertNotNull(result);
        assertEquals(3, toInt(result.get("stamina_cost"))); // 2 + 0.4*3 = 3.2 → int 3
    }

    @Test
    void effectCalculatorInvalidFormulaReturnsDefault() {
        String formula = "{invalid json}";
        Map<String, Object> vars = Map.of();
        Map<String, Object> result = effectCalculator.calculate(formula, vars);
        assertNotNull(result);
        assertEquals(0, toInt(result.getOrDefault("money_gain", 0)));
    }

    // ===== bigDecimal 约束测试 =====

    @Test
    void clampSellPriceBelowBuyTimes0_85() {
        BigDecimal buy = new BigDecimal("100.00");
        BigDecimal sell = new BigDecimal("90.00"); // 90 > 85
        // 不应允许 90 卖出
        BigDecimal maxSell = buy.multiply(new BigDecimal("0.85"));
        assertTrue(sell.compareTo(maxSell) > 0, "sell=90 should exceed buy*0.85=85");
        assertEquals(0, new BigDecimal("85.00").compareTo(maxSell));
    }

    @Test
    void bigDecimalPrecisionForMoney() {
        BigDecimal price = new BigDecimal("7.65");
        BigDecimal qty = new BigDecimal("3");
        BigDecimal total = price.multiply(qty);
        assertEquals(new BigDecimal("22.95"), total);
        // 显示格式化
        assertEquals("23", total.setScale(0, java.math.RoundingMode.HALF_UP).toString());
    }

    // helpers
    private static BigDecimal toBigDecimal(Object obj) {
        if (obj instanceof BigDecimal bd) return bd;
        if (obj instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return BigDecimal.ZERO;
    }

    private static int toInt(Object obj) {
        if (obj instanceof Number n) return n.intValue();
        return 0;
    }
}
