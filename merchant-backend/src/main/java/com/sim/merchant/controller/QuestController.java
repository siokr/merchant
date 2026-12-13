package com.sim.merchant.controller;

import com.sim.merchant.service.QuestService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/quest")
@RequiredArgsConstructor
public class QuestController {

    private final QuestService questService;

    /** 获取当前城市可接取的任务 */
    @GetMapping("/available")
    public Result getAvailable(@RequestAttribute Integer userId) {
        return Result.success(questService.getAvailableQuests(userId));
    }

    /** 接取任务 */
    @PostMapping("/accept")
    public Result accept(@RequestAttribute Integer userId,
                         @RequestBody Map<String, Integer> body) {
        try {
            return Result.success(questService.acceptQuest(userId, body.get("questTemplateId")));
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 我的任务列表 */
    @GetMapping("/my")
    public Result getMyQuests(@RequestAttribute Integer userId) {
        return Result.success(questService.getMyQuests(userId));
    }

    /** 放弃任务 */
    @PostMapping("/abandon")
    public Result abandon(@RequestAttribute Integer userId,
                          @RequestBody Map<String, Long> body) {
        try {
            questService.abandonQuest(userId, body.get("questId"));
            return Result.success("已放弃");
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }
}
