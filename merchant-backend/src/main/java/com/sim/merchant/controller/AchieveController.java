package com.sim.merchant.controller;

import com.sim.merchant.service.AchieveService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/achieve")
@RequiredArgsConstructor
public class AchieveController {

    private final AchieveService achieveService;

    @GetMapping
    public Result getMyAchievements(@RequestAttribute Integer userId) {
        return Result.success(achieveService.getUserAchievements(userId));
    }
}
