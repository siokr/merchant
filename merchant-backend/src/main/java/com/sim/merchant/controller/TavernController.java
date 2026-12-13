package com.sim.merchant.controller;

import com.sim.merchant.service.TavernService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/tavern")
@RequiredArgsConstructor
public class TavernController {

    private final TavernService tavernService;

    @PostMapping("/inquire-price")
    public Result inquirePrice(@RequestAttribute Integer userId) {
        try {
            return Result.success(tavernService.inquirePrice(userId));
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    @PostMapping("/inquire-price-deep")
    public Result inquirePriceDeep(@RequestAttribute Integer userId,
                                   @RequestBody Map<String, Integer> body) {
        try {
            Integer targetCityId = body.get("targetCityId");
            if (targetCityId == null) {
                return Result.fail("请指定目标城市");
            }
            return Result.success(tavernService.inquirePriceDeep(userId, targetCityId));
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    @PostMapping("/inquire-route")
    public Result inquireRoute(@RequestAttribute Integer userId) {
        try {
            return Result.success(tavernService.inquireRoute(userId));
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    @GetMapping("/gossip")
    public Result gossip(@RequestAttribute Integer userId) {
        return Result.success(tavernService.gossip(userId));
    }

    @PostMapping("/hire-guard")
    public Result hireGuard(@RequestAttribute Integer userId) {
        try {
            return Result.success(tavernService.hireGuard(userId));
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    @PostMapping("/buy-item")
    public Result buyItem(@RequestAttribute Integer userId) {
        try {
            return Result.success(tavernService.buyItem(userId));
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }
}
