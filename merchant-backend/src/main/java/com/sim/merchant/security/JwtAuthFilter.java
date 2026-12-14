package com.sim.merchant.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 解析 {@code Authorization: Bearer <token>} 并建立认证上下文。
 *
 * <p>关键点：解析成功后同时把 userId 写入 request attribute，
 * 因此已有的 45 个 Controller 方法（{@code @RequestAttribute Integer userId}）
 * 一行都不需要改就能切到 JWT 身份。</p>
 *
 * <p>这里不负责返回 401：令牌缺失或非法时不建立认证，
 * 由 Spring Security 的过滤器链决定是否拦截并交给
 * {@link RestAuthenticationEntryPoint} 输出统一 JSON。</p>
 */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    /** 与 Controller 中 @RequestAttribute("userId") 约定的属性名 */
    public static final String USER_ID_ATTRIBUTE = "userId";

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            Integer userId = jwtService.parseUserId(header.substring(BEARER_PREFIX.length()).trim());
            if (userId != null) {
                request.setAttribute(USER_ID_ATTRIBUTE, userId);
                UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                        userId, null, List.of(new SimpleGrantedAuthority("ROLE_PLAYER")));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            // 线程池复用，必须清理，避免身份串到下一个请求
            SecurityContextHolder.clearContext();
        }
    }
}
