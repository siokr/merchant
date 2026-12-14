package com.sim.merchant.controller;

import com.sim.merchant.domain.dto.LoginRequest;
import com.sim.merchant.domain.dto.LoginResponse;
import com.sim.merchant.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

/**
 * 认证入口。
 *
 * <p>整改前登录/注册散落在 {@code UserController} 里，且直接返回 {@code User} 实体
 * （含 BCrypt 哈希）。现在认证相关接口只在这里，统一返回令牌。</p>
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 登录。失败返回 HTTP 200 + {@code success:false}：
     * 「账号密码错误」属于业务失败，不应该沿用 401（那是登录态失效的语义）。
     */
    @PostMapping("/login")
    public Result login(@RequestBody @Valid LoginRequest request) {
        Optional<LoginResponse> session = authService.login(request.username(), request.password());
        return session.<Result>map(Result::success)
            .orElseGet(() -> Result.fail("账号或密码错误"));
    }

    /**
     * 注册（multipart，支持同时上传头像），成功后直接返回令牌。
     */
    @PostMapping("/register")
    public Result register(
            @RequestParam("username") String username,
            @RequestParam("password") String password,
            @RequestParam(value = "signature", required = false) String signature,
            @RequestParam(value = "stamina", defaultValue = "10") Integer stamina,
            @RequestParam(value = "luck", defaultValue = "5") Integer luck,
            @RequestParam(value = "charm", defaultValue = "5") Integer charm,
            @RequestParam(value = "perception", defaultValue = "5") Integer perception,
            @RequestParam(value = "avatar", required = false) MultipartFile avatar) {
        try {
            LoginResponse session = authService.register(
                username, password, signature, stamina, luck, charm, perception, avatar);
            return Result.success(session);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.fail(e.getMessage());
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage() != null ? e.getMessage() : "注册失败，请重试");
        }
    }

    /**
     * 当前登录用户（前端刷新页面后用它校验会话是否仍然有效）。
     */
    @GetMapping("/me")
    public Result me(@RequestAttribute Integer userId) {
        return Result.success(authService.findCurrentUser(userId));
    }
}
