package com.sim.merchant.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * JWT 签发与校验。
 *
 * <p>整改前的身份完全来自客户端 {@code X-User-Id} 请求头，任意客户端改一个数字
 * 就能操作别人的账号。现在身份由服务端签发的 HMAC-SHA256 令牌承载。</p>
 */
@Slf4j
@Component
public class JwtService {

    private static final int MIN_SECRET_BYTES = 32;

    /** 与 application.yml 中的默认值保持一致，用于在启动日志里提醒「未覆盖密钥」 */
    private static final String DEV_DEFAULT_SECRET = "dev-only-change-me-please-32bytes-min!";

    private final SecretKey key;
    private final Duration ttl;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.ttl-hours:168}") long ttlHours) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                "app.jwt.secret 至少需要 " + MIN_SECRET_BYTES + " 字节（256 位），当前 "
                    + bytes.length + " 字节。请通过环境变量 JWT_SECRET 配置。");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.ttl = Duration.ofHours(ttlHours);

        if (DEV_DEFAULT_SECRET.equals(secret)) {
            log.warn("当前使用内置的开发用 JWT 密钥，任何拿到仓库的人都能伪造令牌；"
                + "部署到任何公开环境前，请通过环境变量 JWT_SECRET 覆盖（至少 32 字节）。");
        }
    }

    /** 签发令牌，subject 为用户 ID。 */
    public String issue(Integer userId) {
        Instant now = Instant.now();
        return Jwts.builder()
            .subject(String.valueOf(userId))
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plus(ttl)))
            .signWith(key)
            .compact();
    }

    /**
     * 校验令牌并取出用户 ID。
     *
     * @return 合法时返回 userId；签名错误、已过期、格式非法一律返回 {@code null}
     *         （由调用方决定是否返回 401，这里只负责判定）
     */
    public Integer parseUserId(String token) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
            return Integer.valueOf(claims.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("JWT 校验失败: {}", e.getMessage());
            return null;
        }
    }

    public long ttlSeconds() {
        return ttl.toSeconds();
    }
}
