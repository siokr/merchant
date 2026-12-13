package com.sim.merchant.controller;

import com.sim.merchant.service.MarketService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/market")
@RequiredArgsConstructor
public class MarketController {

    private final MarketService marketService;

    @GetMapping("/intel")
    public Result getIntel(@RequestAttribute Integer userId) {
        Map<String, Object> intel = marketService.getIntelSummary(userId);
        return Result.success(intel);
    }
}
