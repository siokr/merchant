package com.sim.merchant.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReputationService {

    private final JdbcTemplate jdbcTemplate;

    /**
     * 增加城市声望
     */
    public void addReputation(Integer userId, Integer cityId, int delta) {
        try {
            jdbcTemplate.update(
                "INSERT INTO city_reputation (user_id, city_id, reputation, level) " +
                "VALUES (?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE reputation = reputation + ?",
                userId, cityId, Math.max(0, delta), getLevel(delta), delta
            );
            // 更新等级
            Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT reputation FROM city_reputation WHERE user_id = ? AND city_id = ?",
                userId, cityId
            );
            int rep = ((Number) row.get("reputation")).intValue();
            jdbcTemplate.update(
                "UPDATE city_reputation SET level = ? WHERE user_id = ? AND city_id = ?",
                getLevel(rep), userId, cityId
            );
        } catch (Exception e) {
            // 表可能尚未创建
            log.warn("声望写入失败 (city_reputation 表可能尚未创建): {}", e.getMessage());
        }
    }

    /**
     * 获取用户在各城市的声望
     */
    public List<Map<String, Object>> getReputations(Integer userId) {
        try {
            return jdbcTemplate.queryForList(
                "SELECT cr.city_id, c.name AS city_name, cr.reputation, cr.level " +
                "FROM city_reputation cr JOIN city c ON cr.city_id = c.id " +
                "WHERE cr.user_id = ? ORDER BY cr.reputation DESC",
                userId
            );
        } catch (Exception e) {
            log.warn("声望查询失败: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * 根据声望值获取声望等级
     */
    private String getLevel(int reputation) {
        if (reputation >= 80) return "名誉市民";
        if (reputation >= 60) return "贵宾";
        if (reputation >= 40) return "常客";
        if (reputation >= 20) return "熟客";
        return "陌生人";
    }

    /**
     * 获取声望等级对应的买卖折扣
     * @return [buyDiscount, sellBonus] — 例如 [-0.05, 0.03] 表示买入价降5%、卖出价涨3%
     */
    public double[] getReputationBonus(Integer userId, Integer cityId) {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT reputation FROM city_reputation WHERE user_id = ? AND city_id = ?",
                userId, cityId
            );
            if (rows.isEmpty()) return new double[]{0, 0};
            int rep = ((Number) rows.get(0).get("reputation")).intValue();
            if (rep >= 80) return new double[]{-0.10, 0.08};
            if (rep >= 60) return new double[]{-0.08, 0.05};
            if (rep >= 40) return new double[]{-0.05, 0.03};
            if (rep >= 20) return new double[]{-0.03, 0};
            return new double[]{0, 0};
        } catch (Exception e) {
            log.warn("声望加成查询失败: {}", e.getMessage());
            return new double[]{0, 0};
        }
    }
}
