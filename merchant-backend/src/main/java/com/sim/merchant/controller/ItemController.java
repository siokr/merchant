package com.sim.merchant.controller;

import com.sim.merchant.domain.dto.ItemQuantityRequest;
import com.sim.merchant.service.ItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 道具列表 / 使用 / 丢弃。
 *
 * <p>整改前这里有一个 {@code POST /equip}：接受客户端传来的
 * itemType / itemName / effectType / effectValue 直接生成一件装备。
 * 玩法里并不存在「手动装备」这个动作（道具由旅行事件或酒馆获得后即生效），
 * 前端也从未调用，因此已删除（ROADMAP T1.3 / T3.6）。</p>
 */
@RestController
@RequestMapping("/api/item")
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    @GetMapping
    public Result getItems(@RequestAttribute Integer userId) {
        return Result.success(itemService.getItems(userId));
    }

    @PostMapping("/use")
    public Result use(@RequestAttribute Integer userId,
                      @RequestBody @Valid ItemQuantityRequest request) {
        try {
            itemService.use(userId, request.itemId(), request.quantity());
            return Result.success("使用成功");
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    @PostMapping("/discard")
    public Result discard(@RequestAttribute Integer userId,
                          @RequestBody @Valid ItemQuantityRequest request) {
        try {
            itemService.discard(userId, request.itemId(), request.quantity());
            return Result.success("丢弃成功");
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }
}
