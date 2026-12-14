package com.sim.merchant.domain.dto;

import com.sim.merchant.domain.User;

import java.math.BigDecimal;

/**
 * 对外暴露的用户信息。
 *
 * <p>整改前登录接口直接返回 {@code User} 实体，把 BCrypt 密码哈希一起发给了前端，
 * 前端又整包存进 localStorage。所有对外响应一律改用本 DTO。</p>
 */
public record UserDTO(
        Integer id,
        String username,
        String avatar,
        String signature,
        String title,
        BigDecimal money
) {
    public static UserDTO from(User user) {
        if (user == null) {
            return null;
        }
        return new UserDTO(
            user.getId(),
            user.getUsername(),
            user.getAvatar(),
            user.getSignature(),
            user.getTitle(),
            user.getMoney()
        );
    }
}
