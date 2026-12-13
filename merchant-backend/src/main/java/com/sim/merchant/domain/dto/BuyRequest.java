package com.sim.merchant.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 购买请求。
 *
 * <p>引入 DTO + Bean Validation 的原因：整改前 Controller 直接接收
 * {@code Map<String, Integer>} 并把 quantity 原样透传给 Service，
 * 负数会通过「资金是否足够」「供给是否足够」两项校验，最终导致
 * {@code money - (-x)} 加钱、{@code supply - (-x)} 加库存（可无限刷钱）。
 * 详见 ROADMAP.md C1。</p>
 */
public record BuyRequest(
        @NotNull(message = "商品 ID 不能为空")
        Integer goodsId,

        @NotNull(message = "购买数量不能为空")
        @Min(value = 1, message = "购买数量必须大于 0")
        @Max(value = 999, message = "单次购买数量不能超过 999")
        Integer quantity
) {
}
