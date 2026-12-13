package com.sim.merchant.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 道具使用 / 丢弃请求。
 *
 * <p>整改前 Controller 用 {@code (Integer) body.get("quantity")} 取值，
 * 缺字段直接 NPE，负数则会让 {@code quantity = quantity - (-x)} 越用越多。</p>
 */
public record ItemQuantityRequest(
        @NotNull(message = "道具 ID 不能为空")
        Integer itemId,

        @NotNull(message = "数量不能为空")
        @Min(value = 1, message = "数量必须大于 0")
        @Max(value = 99, message = "单次数量不能超过 99")
        Integer quantity
) {
}
