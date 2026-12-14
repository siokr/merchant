package com.sim.merchant.service;

import com.sim.merchant.domain.User;
import com.sim.merchant.domain.dto.LoginResponse;
import com.sim.merchant.domain.dto.UserDTO;
import com.sim.merchant.mapper.UserMapper;
import com.sim.merchant.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * 认证用例：登录、注册、按令牌取当前用户。
 *
 * <p>把「校验凭据 → 签发令牌 → 组装对外响应」收在一处，
 * 避免像整改前那样由 Controller 直接返回实体。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    /** 初始属性点总预算（体力 + 运气） */
    private static final int ATTRIBUTE_BUDGET = 20;

    private final UserMapper userMapper;
    private final UserService userService;
    private final JwtService jwtService;

    /**
     * 账号密码登录。
     *
     * @return 凭据错误时返回 empty（由 Controller 转成业务失败提示，而不是 401，
     *         避免前端把「密码打错」当成「登录态失效」跳转）
     */
    public Optional<LoginResponse> login(String username, String password) {
        User user = userService.authenticate(username, password);
        if (user == null) {
            return Optional.empty();
        }
        return Optional.of(toLoginResponse(user));
    }

    /**
     * 注册并直接返回令牌（注册后自动进入游戏，少一次手动登录）。
     */
    @Transactional
    public LoginResponse register(String username,
                                  String password,
                                  String signature,
                                  Integer stamina,
                                  Integer luck,
                                  Integer charm,
                                  Integer perception,
                                  MultipartFile avatar) {
        validateAttributes(stamina, luck);

        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setSignature(signature);
        user.setStamina(stamina);
        user.setMaxStamina(stamina);
        user.setLuck(luck);
        user.setCharm(charm != null ? charm : 5);
        user.setPerception(perception != null ? perception : 5);
        user.setCarryingCapacity(new BigDecimal("100.00"));
        user.setCurrentCityId(1); // 默认洛阳

        userService.register(user, avatar);

        User created = userMapper.findByUsername(username);
        return toLoginResponse(created);
    }

    public UserDTO findCurrentUser(Integer userId) {
        return UserDTO.from(userMapper.findUserById(userId));
    }

    private LoginResponse toLoginResponse(User user) {
        String token = jwtService.issue(user.getId());
        return LoginResponse.of(token, jwtService.ttlSeconds(), UserDTO.from(user));
    }

    private void validateAttributes(Integer stamina, Integer luck) {
        int s = stamina != null ? stamina : 10;
        int l = luck != null ? luck : 5;
        if (s < 1 || s > ATTRIBUTE_BUDGET) {
            throw new IllegalArgumentException("体力必须在 1 到 " + ATTRIBUTE_BUDGET + " 之间");
        }
        if (l < 1 || l > ATTRIBUTE_BUDGET) {
            throw new IllegalArgumentException("运气必须在 1 到 " + ATTRIBUTE_BUDGET + " 之间");
        }
        if (s + l > ATTRIBUTE_BUDGET) {
            throw new IllegalArgumentException(
                "属性点超标！体力 + 运气不能超过 " + ATTRIBUTE_BUDGET + " 点。");
        }
    }
}
