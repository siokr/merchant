package com.sim.merchant.controller;

import com.sim.merchant.domain.User;
import com.sim.merchant.service.ReputationService;
import com.sim.merchant.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;
    @Autowired
    private ReputationService reputationService;

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public User login(@RequestBody User user) {
        return userService.login(user);
    }

    /**
     * 根据ID查询用户
     */
    @GetMapping("/{id}")
    public User findUserById(@PathVariable Integer id) {
        return userService.findUserById(id);
    }

    /**
     * 注册用户
     */
    @PostMapping
    public Result insertUser(
            @RequestParam("username") String username,
            @RequestParam("password") String password,
            @RequestParam(value = "signature", required = false) String signature,
            @RequestParam(value = "stamina", defaultValue = "10") Integer stamina,
            @RequestParam(value = "luck", defaultValue = "5") Integer luck,
            @RequestParam(value = "charm", defaultValue = "5") Integer charm,
            @RequestParam(value = "perception", defaultValue = "5") Integer perception,
            @RequestParam(value = "avatar", required = false) MultipartFile avatar) {

        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setSignature(signature);

        // 数值平衡逻辑：防作弊
        if (stamina + luck > 20) {
            return Result.fail("属性点超标！体力+运气不能超过20点。");
        }

        // 初始化属性
        user.setStamina(stamina);
        user.setMaxStamina(stamina);
        user.setLuck(luck);
        user.setCharm(charm);
        user.setPerception(perception);
        user.setCarryingCapacity(new BigDecimal("100.00"));
        user.setCurrentCityId(1); // 默认洛阳

        try {
            boolean success = userService.register(user, avatar);
            if (success) {
                return Result.success(user);
            } else {
                return Result.fail("注册失败，请重试");
            }
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 更新用户信息
     */
    @PutMapping
    public Result updateUser(
            @RequestParam("id") Integer id,
            @RequestParam("username") String username,
            @RequestParam("password") String password,
            @RequestParam("signature") String signature) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setPassword(password);
        user.setSignature(signature);

        userService.updateUser(user);
        return Result.success(userService.findUserById(id));
    }

    // 上传头像接口
    @PostMapping("/{id}/avatar")
    public Result updateAvatar(@PathVariable Integer id, @RequestParam("file") MultipartFile file) {
        try {
            String newAvatarUrl = userService.updateAvatar(id, file);
            return Result.success(newAvatarUrl);
        } catch (Exception e) {
            return Result.fail("头像上传失败: " + e.getMessage());
        }
    }

    // 为前端获取排行榜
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
