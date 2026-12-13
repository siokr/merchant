package com.sim.merchant.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 卖出请求。数量必须为正，避免「负数量卖出」反向增加持有量。
 */
public record SellRequest(
        @NotNull(message = "持有记录 ID 不能为空")
        Integer playerGoodsId,

        @NotNull(message = "卖出数量不能为空")
        @Min(value = 1, message = "卖出数量必须大于 0")
        @Max(value = 999, message = "单次卖出数量不能超过 999")
        Integer quantity
) {
}
