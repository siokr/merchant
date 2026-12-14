package com.sim.merchant.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 登录请求体。
 */
public record LoginRequest(
        @NotBlank(message = "请填写商号")
        String username,

        @NotBlank(message = "请填写密匙")
        @Size(max = 72, message = "密匙过长")
        String password
) {
}
