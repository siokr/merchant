package com.sim.merchant.controller;

import com.sim.merchant.domain.dto.ItemQuantityRequest;
import com.sim.merchant.service.ItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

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

    /**
     * 装备接口。
     *
     * @deprecated 玩法中没有「手动装备」这个动作（道具通过旅行事件自动获得），
     *             且该方法直接接受客户端传入的 effectValue，属于越权入口。
     *             计划在 ROADMAP.md T3.6 中删除；此处暂不做改动以免影响现有调用。
     */
    @Deprecated
    @PostMapping("/equip")
    public Result equip(@RequestAttribute Integer userId,
                        @RequestBody Map<String, Object> body) {
        return Result.success(itemService.equip(
            userId,
            (String) body.get("itemType"),
            (String) body.get("itemName"),
            (String) body.get("effectType"),
            new BigDecimal(body.get("effectValue").toString())
        ));
    }
}
