package com.sim.merchant.domain.dto;

/**
 * 登录/注册成功的响应：令牌 + 精简后的用户信息。
 *
 * @param token            后续请求放在 {@code Authorization: Bearer <token>}
 * @param tokenType        固定为 Bearer，方便前端统一处理
 * @param expiresInSeconds 有效期，前端可据此决定是否提前续期
 * @param user             不含任何凭据字段
 */
public record LoginResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        UserDTO user
) {
    public static LoginResponse of(String token, long expiresInSeconds, UserDTO user) {
        return new LoginResponse(token, "Bearer", expiresInSeconds, user);
    }
}
