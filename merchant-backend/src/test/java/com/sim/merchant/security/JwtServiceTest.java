package com.sim.merchant.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * JwtService 单元测试。
 *
 * <p>这是本次认证改造的核心不变量：令牌只能被自己签发的密钥解析，
 * 篡改或过期一律视为无效。</p>
 */
class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-must-be-at-least-32-bytes!!";

    private final JwtService jwtService = new JwtService(SECRET, 1);

    @Test
    void issuesTokenThatRoundTripsToSameUserId() {
        String token = jwtService.issue(42);

        assertNotNull(token);
        assertEquals(42, jwtService.parseUserId(token));
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        JwtService other = new JwtService("another-secret-that-is-long-enough-32b!!", 1);
        String foreignToken = other.issue(42);

        // 用别人的密钥签发的令牌必须解析失败（不能靠「格式合法」放行）
        assertNull(jwtService.parseUserId(foreignToken));
    }

    @Test
    void rejectsTamperedToken() {
        String token = jwtService.issue(42);
        String tampered = token.substring(0, token.length() - 1)
            + (token.endsWith("A") ? "B" : "A");

        assertNull(jwtService.parseUserId(tampered));
    }

    @Test
    void rejectsExpiredToken() {
        // ttlHours = 0 等价于签发即过期
        JwtService expired = new JwtService(SECRET, 0);
        String token = expired.issue(42);

        assertNull(expired.parseUserId(token));
    }

    @Test
    void rejectsGarbage() {
        assertNull(jwtService.parseUserId("not-a-jwt"));
        assertNull(jwtService.parseUserId(""));
    }

    @Test
    void reportsTtlInSeconds() {
        assertEquals(3600L, jwtService.ttlSeconds());
    }
}
