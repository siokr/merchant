package com.sim.merchant.controller;

import com.sim.merchant.service.TravelService;
import com.sim.merchant.service.PlayerStatService;
import com.sim.merchant.service.ReputationService;
import com.sim.merchant.service.ReportService;
import com.sim.merchant.mapper.UserMapper;
import com.sim.merchant.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TravelController {

    private final TravelService travelService;
    private final PlayerStatService playerStatService;
    private final ReputationService reputationService;
    private final UserMapper userMapper;
    private final ReportService reportService;

    @GetMapping("/routes")
    public Result getRoutes(@RequestAttribute Integer userId) {
        return Result.success(travelService.getRoutes(userId));
    }

    @PostMapping("/travel")
    public Result travel(@RequestAttribute Integer userId,
                         @RequestBody Map<String, Integer> body) {
        try {
            return Result.success(travelService.travel(userId, body.get("routeId")));
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    @GetMapping("/travel/logs")
    public Result getLogs(@RequestAttribute Integer userId) {
        return Result.success(travelService.getLogs(userId));
    }

    @GetMapping("/game/status")
    public Result getStatus(@RequestAttribute Integer userId) {
        return Result.success(playerStatService.aggregate(userId));
    }

    @PostMapping("/travel/choose")
    public Result choose(@RequestAttribute Integer userId,
                         @RequestBody Map<String, Object> body) {
        try {
            Integer logId = ((Number) body.get("logId")).intValue();
            String choice = (String) body.get("choice");
            return Result.success(travelService.executeChoice(userId, logId, choice));
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    @PostMapping("/game/rest")
    public Result rest(@RequestAttribute Integer userId,
                       @RequestBody(required = false) Map<String, String> body) {
        var stats = playerStatService.aggregate(userId);
        User user = userMapper.findUserById(userId);

        boolean freeRest = body != null && "free".equals(body.get("type"));

        if (freeRest) {
            // 露宿：免费恢复40%体力，但有露营风险（2026-06-20: 惩罚从50%→40%）
            int recover = Math.max(1, stats.getMaxStamina() * 40 / 100);
            int newStamina = Math.min(stats.getStamina() + recover, stats.getMaxStamina());
            user.setStamina(newStamina);
            userMapper.updateUser(user);

            // 露营风险判定
            String campingMsg = travelService.handleCampingRisk(userId);
            String resultMsg = "露宿一夜，体力恢复" + recover + "点。";

            // 露宿消耗5天（2026-06-20: 从4天→5天）
            reportService.addDays(userId, 5);

            if (!campingMsg.isEmpty()) {
                resultMsg += campingMsg;
            } else {
                resultMsg += "一夜平安无事。";
            }
            return Result.success(resultMsg);
        }

        // 旅馆休息：费用按城市分级，声望折扣
        int baseCost = getRestCost(stats.getCurrentCityId());
        double[] repBonus = reputationService.getReputationBonus(userId, stats.getCurrentCityId());
        BigDecimal repDiscount = BigDecimal.valueOf(repBonus[0]); // 负数=折扣
        BigDecimal cost = BigDecimal.valueOf(baseCost)
            .multiply(BigDecimal.ONE.add(repDiscount))
            .setScale(0, java.math.RoundingMode.HALF_UP);
        if (stats.getMoney().compareTo(cost) < 0) {
            return Result.fail("资金不足，可以选择「露宿」免费恢复一半体力");
        }
        user.setMoney(stats.getMoney().subtract(cost));
        user.setStamina(stats.getMaxStamina());
        userMapper.updateUser(user);

        // 旅馆休息消耗3天（2026-06-20: 从2天→3天）
        reportService.addDays(userId, 3);

        return Result.success("旅馆休息，体力完全恢复！花费" + cost + "💰");
    }

    private int getRestCost(Integer cityId) {
        return switch (cityId) {
            case 1, 3 -> 15;  // 洛阳、长安 — 中原大城市，便宜
            case 2 -> 20;      // 金陵 — 江南富庶，中等
            case 4 -> 25;      // 敦煌 — 边疆，较贵
            case 5 -> 30;      // 楼兰 — 西域，最贵
            default -> 20;
        };
    }
}
