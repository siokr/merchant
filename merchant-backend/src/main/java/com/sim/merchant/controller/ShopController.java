package com.sim.merchant.controller;

import com.sim.merchant.domain.dto.BuyRequest;
import com.sim.merchant.domain.dto.SellRequest;
import com.sim.merchant.service.AchieveService;
import com.sim.merchant.service.ShopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shop")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;
    private final AchieveService achieveService;

    @GetMapping
    public Result getShopGoods(@RequestAttribute Integer userId) {
        return Result.success(shopService.getShopGoods(userId));
    }

    /**
     * 购买。数量经 Bean Validation 校验（>=1 且 <=999），Service 层再校验一次。
     */
    @PostMapping("/buy")
    public Result buy(@RequestAttribute Integer userId,
                      @RequestBody @Valid BuyRequest request) {
        try {
            shopService.buy(userId, request.goodsId(), request.quantity());
            List<String> newAchieves = achieveService.checkAndAward(userId, "trade");
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("msg", "购买成功");
            if (!newAchieves.isEmpty()) result.put("newAchievements", newAchieves);
            return Result.success(result);
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    @PostMapping("/sell")
    public Result sell(@RequestAttribute Integer userId,
                       @RequestBody @Valid SellRequest request) {
        try {
            shopService.sell(userId, request.playerGoodsId(), request.quantity());
            List<String> newAchieves = achieveService.checkAndAward(userId, "trade");
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("msg", "卖出成功");
            if (!newAchieves.isEmpty()) result.put("newAchievements", newAchieves);
            return Result.success(result);
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    @GetMapping("/goods/my")
    public Result getMyGoods(@RequestAttribute Integer userId) {
        return Result.success(shopService.getMyGoods(userId));
    }
}
