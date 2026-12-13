package com.sim.merchant.task;

import com.sim.merchant.mapper.CityGoodsPriceMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class SupplyRegenTask {

    private final CityGoodsPriceMapper cityGoodsPriceMapper;

    @Scheduled(fixedRate = 20 * 60 * 1000) // 每20分钟
    public void regenSupply() {
        try {
            double rate = 0.10 + Math.random() * 0.10;
            int updated = cityGoodsPriceMapper.regenAllSupplies(rate);
            if (updated > 0) {
                log.info("供给恢复完成: {} 条记录已恢复 (rate={}%)", updated, String.format("%.1f", rate * 100));
            }
        } catch (Exception e) {
            log.warn("供给恢复失败: {} — 尝试降级方案", e.getMessage());
            try {
                int fallbackUpdated = cityGoodsPriceMapper.regenAllSuppliesFallback(0.10, 100);
                log.info("供给恢复(降级)完成: {} 条记录已更新", fallbackUpdated);
            } catch (Exception e2) {
                log.error("供给恢复完全失败: {}", e2.getMessage());
            }
        }
    }
}
