package com.sim.merchant.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 声望档位的纯函数测试。
 *
 * <p>买卖结算（getReputationBonus）与前端展示（getReputations 附带的 buyDiscount/sellBonus）
 * 共用 bonusFor，这里锁定档位边界，避免两边漂移。</p>
 */
class ReputationServiceTest {

    @Test
    void bonusForBoundaries() {
        assertArrayEquals(new double[]{0, 0}, ReputationService.bonusFor(0));
        assertArrayEquals(new double[]{0, 0}, ReputationService.bonusFor(19));
        assertArrayEquals(new double[]{-0.03, 0}, ReputationService.bonusFor(20));
        assertArrayEquals(new double[]{-0.05, 0.03}, ReputationService.bonusFor(40));
        assertArrayEquals(new double[]{-0.08, 0.05}, ReputationService.bonusFor(60));
        assertArrayEquals(new double[]{-0.10, 0.08}, ReputationService.bonusFor(80));
        assertArrayEquals(new double[]{-0.10, 0.08}, ReputationService.bonusFor(999));
    }

    @Test
    void nextLevelAt() {
        assertEquals(20, ReputationService.nextLevelAt(0));
        assertEquals(20, ReputationService.nextLevelAt(19));
        assertEquals(40, ReputationService.nextLevelAt(20));
        assertEquals(60, ReputationService.nextLevelAt(40));
        assertEquals(80, ReputationService.nextLevelAt(60));
        assertEquals(80, ReputationService.nextLevelAt(79));
        assertNull(ReputationService.nextLevelAt(80));
        assertNull(ReputationService.nextLevelAt(120));
    }
}
