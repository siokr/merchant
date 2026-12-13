package com.sim.merchant.task;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 价格漂移任务：每30分钟随机选取20%商品，价格在±15%内漂移
 * 模拟市场情绪波动，让套利空间动态化
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class PriceDriftTask {

    private final JdbcTemplate jdbcTemplate;
    private final Random random = new Random();

    @Scheduled(fixedRate = 30 * 60 * 1000) // 每30分钟
    public void driftPrices() {
        try {
            List<Map<String, Object>> allPrices = jdbcTemplate.queryForList(
                "SELECT id, buy_price, sell_price FROM city_goods_price"
            );
            if (allPrices.isEmpty()) return;

            int driftCount = 0;
            for (Map<String, Object> row : allPrices) {
                // 20% 概率选中每条记录
                if (random.nextDouble() > 0.20) continue;

                Long id = ((Number) row.get("id")).longValue();
                BigDecimal buyPrice = (BigDecimal) row.get("buy_price");
                BigDecimal sellPrice = (BigDecimal) row.get("sell_price");

                // ±15% 随机漂移
                double driftFactor = 1.0 + (random.nextDouble() - 0.5) * 0.30; // 0.85 ~ 1.15
                BigDecimal newBuy = buyPrice.multiply(BigDecimal.valueOf(driftFactor))
                    .setScale(2, RoundingMode.HALF_UP);
                BigDecimal newSell = sellPrice.multiply(BigDecimal.valueOf(driftFactor))
                    .setScale(2, RoundingMode.HALF_UP);

                // 确保买入价不低于1，卖出价不高于买入价的85%
                if (newBuy.compareTo(BigDecimal.ONE) < 0) newBuy = BigDecimal.ONE;
                BigDecimal maxSell = newBuy.multiply(new BigDecimal("0.85")).setScale(2, RoundingMode.HALF_UP);
                if (newSell.compareTo(maxSell) > 0) {
                    newSell = maxSell;
                }

                jdbcTemplate.update(
                    "UPDATE city_goods_price SET buy_price = ?, sell_price = ?, last_updated = NOW() WHERE id = ?",
                    newBuy, newSell, id
                );
                driftCount++;
            }

            if (driftCount > 0) {
                log.info("价格漂移完成: {} 条记录已更新", driftCount);
            }
        } catch (Exception e) {
            log.warn("价格漂移失败: {}", e.getMessage());
        }
    }
}
