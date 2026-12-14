package com.sim.merchant.controller;

import com.sim.merchant.domain.dto.UserDTO;
import com.sim.merchant.service.ReputationService;
import com.sim.merchant.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 玩家资料与排行榜。
 *
 * <p>认证相关（登录/注册）已迁到 {@code AuthController}；
 * 所有写操作的目标用户一律取自令牌（{@code @RequestAttribute Integer userId}），
 * 不再接受请求体里的 id —— 整改前 {@code PUT /api/users?id=别人} 可以直接改他人密码。</p>
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final ReputationService reputationService;

    /**
     * 根据 ID 查询用户（对外只暴露 {@link UserDTO}，不含密码）。
     */
    @GetMapping("/{id}")
    public Result findUserById(@PathVariable Integer id) {
        UserDTO user = UserDTO.from(userService.findUserById(id));
        if (user == null) {
            return Result.fail("用户不存在");
        }
        return Result.success(user);
    }

    /**
     * 修改自己的资料。password 可选，提供则会重新哈希。
     */
    @PutMapping
    public Result updateProfile(@RequestAttribute Integer userId,
                                @RequestParam(value = "username", required = false) String username,
                                @RequestParam(value = "password", required = false) String password,
                                @RequestParam(value = "signature", required = false) String signature) {
        return Result.success(
            UserDTO.from(userService.updateProfile(userId, username, password, signature)));
    }

    /**
     * 上传头像：只能改自己的（路径里的 id 必须与令牌一致）。
     */
    @PostMapping("/{id}/avatar")
    public Result updateAvatar(@RequestAttribute Integer userId,
                               @PathVariable Integer id,
                               @RequestParam("file") MultipartFile file) {
        if (!userId.equals(id)) {
            return Result.fail(Result.CODE_FORBIDDEN, "无权修改他人头像");
        }
        try {
            String newAvatarUrl = userService.updateAvatar(id, file);
            return Result.success(newAvatarUrl);
        } catch (Exception e) {
            return Result.fail("头像上传失败: " + e.getMessage());
        }
    }

    // 财富排行榜
    @GetMapping("/rank")
    public Result getRichList() {
        return Result.success(userService.getRichList());
    }

    // 分类排行榜：achieve / travel
    @GetMapping("/rank/{type}")
    public Result getRankByType(@PathVariable String type) {
        return switch (type) {
            case "achieve" -> Result.success(userService.getAchieveRank());
            case "travel" -> Result.success(userService.getTravelRank());
            default -> Result.success(userService.getRichList());
        };
    }

    // 城市声望
    @GetMapping("/reputation")
    public Result getReputation(@RequestAttribute Integer userId) {
        return Result.success(reputationService.getReputations(userId));
    }
}
