package com.sim.merchant.service;

import com.sim.merchant.domain.*;
import com.sim.merchant.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AchieveService {

    private final AchievementMapper achievementMapper;
    private final UserMapper userMapper;
    private final PlayerPartnerMapper playerPartnerMapper;
    private final PlayerItemMapper playerItemMapper;
    private final TravelLogMapper travelLogMapper;
    private final TavernIntelMapper tavernIntelMapper;

    // ===== 成就检查 =====

    /**
     * 检查并发放成就，返回本次新达成的成就名称列表（用于前端弹窗）
     */
    @Transactional
    public List<String> checkAndAward(Integer userId, String triggerType) {
        User user = userMapper.findUserById(userId);
        List<Achievement> allAch;
        try {
            allAch = achievementMapper.findAll();
        } catch (Exception e) {
            return List.of();
        }
        List<PlayerAchievement> completed = achievementMapper.findByUserId(userId);
        Set<Integer> completedIds = new HashSet<>();
        for (var c : completed) {
            if (c.getCompleted() == 1) completedIds.add(c.getAchieveId());
        }

        List<String> newlyCompleted = new ArrayList<>();

        for (Achievement ach : allAch) {
            if (completedIds.contains(ach.getId())) continue;

            int progress = calcProgress(user, ach, triggerType);
            // 限制进度不超过目标值（避免前端显示 7/5 等异常）
            progress = Math.min(progress, ach.getTargetValue());
            PlayerAchievement pa = achievementMapper.findByUserAndAchieve(userId, ach.getId());
            if (pa == null) {
                pa = new PlayerAchievement();
                pa.setUserId(userId);
                pa.setAchieveId(ach.getId());
                pa.setProgress(0);
                pa.setCompleted(0);
                achievementMapper.insertPlayerAchievement(pa);
            }

            pa.setProgress(progress);
            if (progress >= ach.getTargetValue()) {
                pa.setCompleted(1);
                pa.setCompletedAt(LocalDateTime.now());
                newlyCompleted.add(ach.getName());
            }
            achievementMapper.updatePlayerAchievement(pa);
        }

        // 称号升级
        updateTitle(userId);

        return newlyCompleted;
    }

    private int calcProgress(User user, Achievement ach, String triggerType) {
        String key = ach.getAchieveKey();
        return switch (key) {
            case "first_money" ->
                user.getMoney().compareTo(BigDecimal.valueOf(2000)) >= 0 ? 1 : 0;
            case "rich_10k" ->
                user.getMoney().compareTo(BigDecimal.valueOf(10000)) >= 0 ? 1 : 0;
            case "rich_50k" ->
                user.getMoney().compareTo(BigDecimal.valueOf(50000)) >= 0 ? 1 : 0;
            case "visit_2" -> {
                String v = user.getVisitedCities();
                yield v != null ? Math.min(1, v.split(",").length >= 2 ? 1 : 0) : 0;
            }
            case "visit_all" -> {
                String v = user.getVisitedCities();
                yield v != null ? Math.min(1, v.split(",").length >= 5 ? 1 : 0) : 0;
            }
            case "reach_dunhuang" -> {
                String v = user.getVisitedCities();
                yield (v != null && v.contains("4")) ? 1 : 0;
            }
            case "reach_loulan" -> {
                String v = user.getVisitedCities();
                yield (v != null && v.contains("5")) ? 1 : 0;
            }
            case "travel_count" -> user.getTravelCount() != null ? user.getTravelCount() : 0;
            case "three_partners" -> {
                var partners = playerPartnerMapper.findByUserId(user.getId());
                yield partners != null ? partners.size() : 0;
            }
            case "five_items" -> {
                var items = playerItemMapper.findByUserId(user.getId());
                yield items != null ? items.size() : 0;
            }
            case "full_equip" -> {
                var partners = playerPartnerMapper.findByUserId(user.getId());
                var items = playerItemMapper.findByUserId(user.getId());
                int pCount = partners != null ? partners.size() : 0;
                int iCount = items != null ? items.size() : 0;
                yield Math.min(pCount >= 3 ? 1 : 0, iCount >= 5 ? 1 : 0);
            }
            // 2026-06-20 P2 新增成就
            case "profit_2000" -> {
                var logs = travelLogMapper.findLogsByUserId(user.getId());
                yield logs != null ? logs.stream()
                    .mapToInt(l -> l.getProfit() != null ? l.getProfit().intValue() : 0)
                    .max().orElse(0) : 0;
            }
            case "zero_loss_10" -> {
                var logs = travelLogMapper.findLogsByUserId(user.getId());
                yield logs != null ? (int) logs.stream()
                    .filter(l -> l.getEventDesc() != null && !l.getEventDesc().contains("损失"))
                    .count() : 0;
            }
            case "intel_master" -> tavernIntelMapper.countTodayByUserId(user.getId()); // 累计（需改SQL为总计）
            case "tavern_regular" -> {
                // 在不同城市酒馆消费过（需额外追踪，暂用访问城市数近似）
                String v = user.getVisitedCities();
                yield v != null ? v.split(",").length : 0;
            }
            case "year_champion" -> 0; // P3: 需要年度结算后刷新
            default -> 0;
        };
    }

    // ===== 称号系统 =====

    private static final String[] TITLES = {"行脚商人", "商会掌柜", "丝路大亨"};

    public void updateTitle(Integer userId) {
        int completed = achievementMapper.countCompleted(userId);
        User user = userMapper.findUserById(userId);
        String title;

        if (completed >= 10) title = TITLES[2];
        else if (completed >= 5) title = TITLES[1];
        else title = TITLES[0];

        // 特殊称号检查
        if (user.getMoney() != null && user.getMoney().compareTo(BigDecimal.valueOf(100000)) >= 0) {
            title = "商界巨擘";
        }
        if (completed >= 15) title = "传奇商旅";

        user.setTitle(title);
        userMapper.updateUser(user);
    }

    // ===== 查询接口 =====

    public Map<String, Object> getUserAchievements(Integer userId) {
        List<Achievement> allAch;
        try {
            allAch = achievementMapper.findAll();
        } catch (Exception e) {
            // 成就表尚未创建，返回空列表
            User user = userMapper.findUserById(userId);
            return Map.of("achievements", List.of(), "title",
                user.getTitle() != null ? user.getTitle() : "行脚商人");
        }

        List<PlayerAchievement> progress;
        try {
            progress = achievementMapper.findByUserId(userId);
        } catch (Exception e) {
            progress = List.of();
        }

        Map<Integer, PlayerAchievement> progressMap = new HashMap<>();
        for (var p : progress) progressMap.put(p.getAchieveId(), p);

        List<Map<String, Object>> result = new ArrayList<>();
        for (var ach : allAch) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("achieveId", ach.getId());
            item.put("name", ach.getName());
            item.put("description", ach.getDescription());
            item.put("icon", ach.getIcon());
            item.put("category", ach.getCategory());
            item.put("targetValue", ach.getTargetValue());
            PlayerAchievement pa = progressMap.get(ach.getId());
            item.put("progress", pa != null ? pa.getProgress() : 0);
            item.put("completed", pa != null && pa.getCompleted() == 1);
            result.add(item);
        }
        User user = userMapper.findUserById(userId);
        return Map.of("achievements", result, "title",
            user.getTitle() != null ? user.getTitle() : "行脚商人");
    }
}
