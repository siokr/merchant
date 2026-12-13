package com.sim.merchant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sim.merchant.domain.PlayerQuest;
import com.sim.merchant.domain.QuestTemplate;
import com.sim.merchant.domain.User;
import com.sim.merchant.mapper.PlayerGoodsMapper;
import com.sim.merchant.mapper.QuestTemplateMapper;
import com.sim.merchant.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestService {

    private final QuestTemplateMapper questTemplateMapper;
    private final UserMapper userMapper;
    private final PlayerGoodsMapper playerGoodsMapper;
    private final JdbcTemplate jdbcTemplate;
    private final ReputationService reputationService;
    private final ReportService reportService;

    /**
     * 获取当前城市可接取的委托任务
     */
    public List<Map<String, Object>> getAvailableQuests(Integer userId) {
        User user = userMapper.findUserById(userId);
        Integer cityId = user.getCurrentCityId();

        // 获取该城市声望
        int rep = 0;
        try {
            var rows = jdbcTemplate.queryForList(
                "SELECT reputation FROM city_reputation WHERE user_id = ? AND city_id = ?",
                userId, cityId
            );
            if (!rows.isEmpty()) {
                rep = ((Number) rows.get(0).get("reputation")).intValue();
            }
        } catch (Exception ignored) {}

        List<QuestTemplate> templates = questTemplateMapper.findAvailableByCity(cityId, rep);

        // 获取当前活跃任务数
        int activeCount = getActiveCount(userId);
        int maxActive = 3;

        List<Map<String, Object>> result = new ArrayList<>();
        for (QuestTemplate qt : templates) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("questTemplateId", qt.getId());
            item.put("title", qt.getTitle());
            item.put("description", qt.getDescription());
            item.put("goodsName", qt.getGoodsName());
            item.put("requiredQty", qt.getRequiredQty());
            item.put("rewardMoney", qt.getRewardMoney());
            item.put("rewardReputation", qt.getRewardReputation());
            item.put("timeLimitMin", qt.getTimeLimitMin());
            item.put("difficulty", qt.getDifficulty());
            item.put("toCityName", getCityName(qt.getToCityId()));
            item.put("canAccept", activeCount < maxActive);
            result.add(item);
        }
        return result;
    }

    /**
     * 接取委托任务
     */
    @Transactional
    public PlayerQuest acceptQuest(Integer userId, Integer questTemplateId) {
        if (getActiveCount(userId) >= 3) {
            throw new RuntimeException("同时最多接取3个委托任务");
        }

        QuestTemplate qt = questTemplateMapper.selectById(questTemplateId);
        if (qt == null) throw new RuntimeException("任务不存在");

        User user = userMapper.findUserById(userId);
        if (!user.getCurrentCityId().equals(qt.getFromCityId())) {
            throw new RuntimeException("必须在任务发布城市接取");
        }

        PlayerQuest pq = new PlayerQuest();
        pq.setUserId(userId);
        pq.setQuestTemplateId(questTemplateId);
        pq.setQuestType(qt.getQuestType());
        pq.setGoodsId(qt.getGoodsId());
        pq.setGoodsName(qt.getGoodsName());
        pq.setFromCityId(qt.getFromCityId());
        pq.setToCityId(qt.getToCityId());
        pq.setRequiredQty(qt.getRequiredQty());
        pq.setRewardPerUnit(qt.getRewardMoney());
        pq.setBonusReward(qt.getRewardMoney());
        pq.setStatus("active");
        pq.setProgress(0);
        pq.setAcceptedAt(LocalDateTime.now());
        pq.setExpiresAt(LocalDateTime.now().plusMinutes(qt.getTimeLimitMin()));
        pq.setCreatedAt(LocalDateTime.now());
        pq.setUpdatedAt(LocalDateTime.now());

        jdbcTemplate.update(
            "INSERT INTO player_quest (user_id, quest_template_id, quest_type, goods_id, goods_name, " +
            "from_city_id, to_city_id, required_qty, reward_per_unit, bonus_reward, status, progress, " +
            "accepted_at, expires_at, created_at, updated_at) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            pq.getUserId(), pq.getQuestTemplateId(), pq.getQuestType(), pq.getGoodsId(),
            pq.getGoodsName(), pq.getFromCityId(), pq.getToCityId(), pq.getRequiredQty(),
            pq.getRewardPerUnit(), pq.getBonusReward(), pq.getStatus(), pq.getProgress(),
            pq.getAcceptedAt(), pq.getExpiresAt(), pq.getCreatedAt(), pq.getUpdatedAt()
        );

        return pq;
    }

    /**
     * 获取玩家活跃任务列表
     */
    public List<Map<String, Object>> getMyQuests(Integer userId) {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM player_quest WHERE user_id = ? AND status = 'active' " +
                "ORDER BY expires_at ASC", userId
            );
            // 检查过期
            for (var row : rows) {
                LocalDateTime expiresAt = row.get("expires_at") != null ?
                    (LocalDateTime) row.get("expires_at") : null;
                if (expiresAt != null && expiresAt.isBefore(LocalDateTime.now())) {
                    jdbcTemplate.update(
                        "UPDATE player_quest SET status = 'expired' WHERE id = ?",
                        row.get("id")
                    );
                    row.put("status", "expired");
                }
                // 添加目标城市名称
                Integer toCityId = row.get("to_city_id") instanceof Number ?
                    ((Number) row.get("to_city_id")).intValue() : null;
                row.put("toCityName", getCityName(toCityId));
            }
            return rows;
        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * 检查并完成委托（在到达城市时调用）
     * 返回完成的任务列表
     */
    @Transactional
    public List<Map<String, Object>> checkAndCompleteQuests(Integer userId, Integer arrivedCityId) {
        List<Map<String, Object>> completed = new ArrayList<>();
        try {
            List<Map<String, Object>> activeQuests = jdbcTemplate.queryForList(
                "SELECT * FROM player_quest WHERE user_id = ? AND status = 'active' AND to_city_id = ?",
                userId, arrivedCityId
            );

            for (var row : activeQuests) {
                Long pqId = ((Number) row.get("id")).longValue();
                Integer goodsId = row.get("goods_id") instanceof Number ?
                    ((Number) row.get("goods_id")).intValue() : null;

                if (goodsId == null) continue;

                // 检查玩家是否携带所需商品
                var goodsList = playerGoodsMapper.findPlayerGoodsForEvent(userId);
                int available = 0;
                for (var g : goodsList) {
                    if (g.get("goods_id") != null &&
                        Integer.valueOf(g.get("goods_id").toString()).equals(goodsId)) {
                        available += (Integer) g.get("quantity");
                    }
                }

                Integer requiredQty = ((Number) row.get("required_qty")).intValue();
                if (available >= requiredQty) {
                    // 完成！扣减商品
                    for (var g : goodsList) {
                        if (g.get("goods_id") != null &&
                            Integer.valueOf(g.get("goods_id").toString()).equals(goodsId)) {
                            Integer pgId = (Integer) g.get("id");
                            playerGoodsMapper.reduceQuantity(pgId, requiredQty);
                            break;
                        }
                    }

                    // 发放奖励
                    User user = userMapper.findUserById(userId);
                    BigDecimal reward = (BigDecimal) row.get("bonus_reward");
                    user.setMoney(user.getMoney().add(reward != null ? reward : BigDecimal.ZERO));
                    userMapper.updateUser(user);

                    // 增加声望
                    Integer fromCityId = row.get("from_city_id") instanceof Number ?
                        ((Number) row.get("from_city_id")).intValue() : null;
                    if (fromCityId != null) {
                        reputationService.addReputation(userId, fromCityId, 10);
                    }

                    // 更新任务状态
                    jdbcTemplate.update(
                        "UPDATE player_quest SET status = 'completed', progress = ?, " +
                        "completed_at = NOW(), updated_at = NOW() WHERE id = ?",
                        requiredQty, pqId
                    );

                    // 年度任务计数+1
                    User yearUpdate = new User();
                    yearUpdate.setId(userId);
                    int yqc = user.getYearQuestCount() != null ? user.getYearQuestCount() : 0;
                    yearUpdate.setYearQuestCount(yqc + 1);
                    userMapper.updateUser(yearUpdate);

                    Map<String, Object> info = new LinkedHashMap<>();
                    info.put("title", row.get("goods_name") + "委托完成");
                    info.put("reward", reward);
                    completed.add(info);
                }
            }
        } catch (Exception e) {
            // 容错
        }
        return completed;
    }

    /**
     * 放弃委托
     */
    public void abandonQuest(Integer userId, Long questId) {
        jdbcTemplate.update(
            "UPDATE player_quest SET status = 'expired', updated_at = NOW() " +
            "WHERE id = ? AND user_id = ? AND status = 'active'",
            questId, userId
        );
    }

    private int getActiveCount(Integer userId) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM player_quest WHERE user_id = ? AND status = 'active'",
                Integer.class, userId
            );
            return count != null ? count : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    // 2026-06-20 P3: 移至 CityUtils（CityUtils 已内置 null 处理）
    private String getCityName(Integer cityId) { return com.sim.merchant.util.CityUtils.getName(cityId); }
}
