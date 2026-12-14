package com.sim.merchant.service;

import com.sim.merchant.domain.User;
import com.sim.merchant.mapper.UserMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.io.File;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
public class UserService {
    @Autowired
    private UserMapper userMapper;

    private static final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private static final String BASE_URL = "http://localhost:8081/images/";

    /**
     * 校验账号密码，成功返回用户，失败返回 {@code null}。
     *
     * <p>兼容创业初期的明文密码：一旦命中明文，立即升级为 BCrypt 再返回
     * （迁移完成后再删除这段降级逻辑即可）。</p>
     */
    public User authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null) {
            return null;
        }
        User dbUser = userMapper.findByUsername(username);
        if (dbUser == null || dbUser.getPassword() == null) {
            return null;
        }
        if (encoder.matches(password, dbUser.getPassword())) {
            return dbUser;
        }
        // 降级：明文比对（旧数据兼容），命中后自动升级
        if (password.equals(dbUser.getPassword())) {
            dbUser.setPassword(encoder.encode(password));
            userMapper.updateUser(dbUser);
            log.info("用户 {} 的密码已升级为 BCrypt", dbUser.getUsername());
            return dbUser;
        }
        return null;
    }

    // 根据ID查用户
    public User findUserById(Integer id) {
        return userMapper.findUserById(id);
    }

    // 注册
    public boolean register(User user, MultipartFile avatar) {
        if (userMapper.existsByUsername(user.getUsername()) > 0) {
            throw new RuntimeException("用户名已存在");
        }

        if (avatar != null && !avatar.isEmpty()) {
            String url = uploadFile(avatar);
            user.setAvatar(url);
        } else {
            user.setAvatar("https://api.dicebear.com/7.x/adventurer/svg?seed=" + user.getUsername());
        }

        // 初始化数值
        if (user.getMoney() == null)
            user.setMoney(new BigDecimal("1500.00"));
        if (user.getStamina() == null)
            user.setStamina(20);
        if (user.getMaxStamina() == null)
            user.setMaxStamina(20);
        if (user.getLuck() == null)
            user.setLuck(5);
        if (user.getCharm() == null)
            user.setCharm(5);
        if (user.getPerception() == null)
            user.setPerception(5);
        if (user.getCarryingCapacity() == null)
            user.setCarryingCapacity(new BigDecimal("100.00"));
        if (user.getCurrentCityId() == null)
            user.setCurrentCityId(1); // 默认洛阳
        // 2026-06-20 P3: BCrypt 密码哈希
        user.setPassword(encoder.encode(user.getPassword()));

        if (user.getSignature() == null)
            user.setSignature("新手商人，请多关照");
        if (user.getTitle() == null)
            user.setTitle("行脚商人");
        if (user.getTravelCount() == null)
            user.setTravelCount(0);
        if (user.getMaxStaminaBonus() == null)
            user.setMaxStaminaBonus(0);

        return userMapper.insertUser(user) > 0;
    }

    /**
     * 更新当前登录用户的可编辑资料。
     *
     * <p>只允许改自己的资料（userId 来自令牌）；密码若提供则必须重新哈希，
     * 否则会把明文写进库。</p>
     */
    public User updateProfile(Integer userId, String username, String password, String signature) {
        User patch = new User();
        patch.setId(userId);
        patch.setUsername(username);
        patch.setSignature(signature);
        if (password != null && !password.isBlank()) {
            patch.setPassword(encoder.encode(password));
        }
        userMapper.updateUser(patch);
        return userMapper.findUserById(userId);
    }

    public String updateAvatar(Integer userId, MultipartFile file) {
        // 1. 上传文件拿到 URL
        String newUrl = uploadFile(file);

        // 2. 更新数据库
        User user = new User();
        user.setId(userId);
        user.setAvatar(newUrl);
        userMapper.updateUser(user);

        return newUrl;
    }

    // 上传文件到项目根目录的 uploads 文件夹
    private String uploadFile(MultipartFile file) {
        try {
            // 1. 获取项目根路径
            String projectPath = System.getProperty("user.dir");

            // 2. 拼接出保存文件夹: 项目根目录/uploads/
            String savePath = projectPath + File.separator + "uploads" + File.separator;

            // 3. 生成文件名
            String fileName = UUID.randomUUID() + ".jpg";

            // 4. 创建文件对象
            File dest = new File(savePath + fileName);

            // 5. 自动创建文件夹
            if (!dest.getParentFile().exists()) {
                dest.getParentFile().mkdirs();
            }

            // 6. 保存
            file.transferTo(dest);

            // 7. 返回 URL
            return BASE_URL + fileName;

        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("图片上传失败");
        }
    }

    // 获取富豪榜
    public List<User> getRichList() {
        return userMapper.findRichList();
    }

    // 获取成就榜
    public List<Map<String, Object>> getAchieveRank() {
        return userMapper.findAchieveRank();
    }

    // 获取旅行榜
    public List<Map<String, Object>> getTravelRank() {
        return userMapper.findTravelRank();
    }

}
