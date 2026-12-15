package com.lifeos.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifeos.auth.dto.AuthDtos;
import com.lifeos.common.BusinessException;
import com.lifeos.security.CurrentUserUtil;
import com.lifeos.security.JwtTokenProvider;
import com.lifeos.task.entity.ChecklistTemplate;
import com.lifeos.task.entity.TaskCategory;
import com.lifeos.task.mapper.ChecklistTemplateMapper;
import com.lifeos.task.mapper.TaskCategoryMapper;
import com.lifeos.user.entity.User;
import com.lifeos.user.entity.UserSetting;
import com.lifeos.user.mapper.UserMapper;
import com.lifeos.user.mapper.UserSettingMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AuthService {
    private final UserMapper userMapper;
    private final UserSettingMapper userSettingMapper;
    private final TaskCategoryMapper taskCategoryMapper;
    private final ChecklistTemplateMapper checklistTemplateMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final ObjectMapper objectMapper;

    public AuthService(
            UserMapper userMapper,
            UserSettingMapper userSettingMapper,
            TaskCategoryMapper taskCategoryMapper,
            ChecklistTemplateMapper checklistTemplateMapper,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            ObjectMapper objectMapper
    ) {
        this.userMapper = userMapper;
        this.userSettingMapper = userSettingMapper;
        this.taskCategoryMapper = taskCategoryMapper;
        this.checklistTemplateMapper = checklistTemplateMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        validatePasswordStrength(req.password());
        ensureEmailAvailable(email);

        LocalDateTime now = LocalDateTime.now();
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setNickname(req.nickname().trim());
        user.setIsGuest(false);
        user.setTokenVersion(1);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userMapper.insert(user);

        initNewUserDefaults(user.getId(), now);

        String token = jwtTokenProvider.createToken(user.getId(), user.getTokenVersion(), false);
        return new AuthDtos.AuthResponse(token, toUserInfo(user));
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
        if (user == null) {
            throw BusinessException.unauthorized("该邮箱尚未注册，请检查邮箱或先注册账号");
        }
        if (user.getPasswordHash() == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw BusinessException.unauthorized("密码错误，请重新输入");
        }
        String token = jwtTokenProvider.createToken(user.getId(), user.getTokenVersion(), Boolean.TRUE.equals(user.getIsGuest()));
        return new AuthDtos.AuthResponse(token, toUserInfo(user));
    }

    @Transactional
    public void logout() {
        Long userId = CurrentUserUtil.requireUserId();
        User user = userMapper.selectById(userId);
        if (user != null) {
            user.setTokenVersion((user.getTokenVersion() == null ? 1 : user.getTokenVersion()) + 1);
            user.setUpdatedAt(LocalDateTime.now());
            userMapper.updateById(user);
        }
    }

    @Transactional
    public AuthDtos.AuthResponse createGuest() {
        LocalDateTime now = LocalDateTime.now();
        User guest = new User();
        guest.setNickname("体验用户");
        guest.setIsGuest(true);
        guest.setTokenVersion(1);
        guest.setCreatedAt(now);
        guest.setUpdatedAt(now);
        userMapper.insert(guest);

        initNewUserDefaults(guest.getId(), now);

        String token = jwtTokenProvider.createToken(guest.getId(), guest.getTokenVersion(), true);
        return new AuthDtos.AuthResponse(token, toUserInfo(guest));
    }

    @Transactional
    public AuthDtos.AuthResponse upgradeGuest(AuthDtos.GuestUpgradeRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.unauthorized("用户不存在");
        }
        if (!Boolean.TRUE.equals(user.getIsGuest())) {
            throw BusinessException.forbidden("当前账号已是正式账号，无需转正");
        }
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        validatePasswordStrength(req.password());
        ensureEmailAvailable(email);

        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        if (req.nickname() != null && !req.nickname().isBlank()) {
            user.setNickname(req.nickname().trim());
        }
        user.setIsGuest(false);
        user.setTokenVersion((user.getTokenVersion() == null ? 1 : user.getTokenVersion()) + 1);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);

        String newToken = jwtTokenProvider.createToken(user.getId(), user.getTokenVersion(), false);
        return new AuthDtos.AuthResponse(newToken, toUserInfo(user));
    }

    private void ensureEmailAvailable(String email) {
        Long count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
        if (count != null && count > 0) {
            throw BusinessException.conflict("该邮箱已被注册，请直接登录或更换其他邮箱");
        }
    }

    public static void validatePasswordStrength(String password) {
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw BusinessException.badRequest("密码须至少 8 位且同时包含字母与数字");
        }
    }

    private void initNewUserDefaults(Long userId, LocalDateTime now) {
        UserSetting setting = new UserSetting();
        setting.setUserId(userId);
        setting.setThemeMode("SYSTEM");
        setting.setFocusDefaultMin(25);
        setting.setShortBreakMin(5);
        setting.setLongBreakMin(15);
        setting.setUpdatedAt(now);
        userSettingMapper.insert(setting);

        List<String[]> categories = List.of(
                new String[]{"学习", "#3B82F6"},
                new String[]{"工作", "#6366F1"},
                new String[]{"生活", "#10B981"},
                new String[]{"运动", "#F59E0B"},
                new String[]{"其他", "#64748B"}
        );
        for (int i = 0; i < categories.size(); i++) {
            TaskCategory c = new TaskCategory();
            c.setUserId(userId);
            c.setName(categories.get(i)[0]);
            c.setColor(categories.get(i)[1]);
            c.setIsDefault(true);
            c.setSortOrder(i);
            c.setCreatedAt(now);
            taskCategoryMapper.insert(c);
        }

        insertDefaultTemplate(userId, "考试必带", 0, now, List.of(
                Map.of("itemName", "身份证与学生证", "locationHint", "书桌左抽屉证件袋"),
                Map.of("itemName", "纸质准考证", "locationHint", "书桌文件架"),
                Map.of("itemName", "2B铅笔、橡皮与黑色签字笔", "locationHint", "笔袋内"),
                Map.of("itemName", "听力耳机与备用电池", "locationHint", "桌面收纳盒")
        ));
        insertDefaultTemplate(userId, "答辩/汇报必带", 1, now, List.of(
                Map.of("itemName", "笔记本电脑与电源适配器", "locationHint", "双肩包电脑隔层"),
                Map.of("itemName", "备用 U 盘（含 PPT 与源码备份）", "locationHint", "数码收纳袋"),
                Map.of("itemName", "纸质文档/论文打印稿", "locationHint", "书桌文件夹")
        ));
        insertDefaultTemplate(userId, "周末回家必带", 2, now, List.of(
                Map.of("itemName", "宿舍钥匙与门禁卡", "locationHint", "门后挂钩/书桌左上角"),
                Map.of("itemName", "手机充电器与充电宝", "locationHint", "床头插线板旁"),
                Map.of("itemName", "降噪耳机", "locationHint", "书包前夹层")
        ));
    }

    private void insertDefaultTemplate(Long userId, String name, int order, LocalDateTime now, List<Map<String, String>> items) {
        try {
            ChecklistTemplate tpl = new ChecklistTemplate();
            tpl.setUserId(userId);
            tpl.setName(name);
            tpl.setItemsJson(objectMapper.writeValueAsString(items));
            tpl.setIsDefault(true);
            tpl.setSortOrder(order);
            tpl.setCreatedAt(now);
            tpl.setUpdatedAt(now);
            checklistTemplateMapper.insert(tpl);
        } catch (Exception ignored) {
        }
    }

    public static AuthDtos.UserInfo toUserInfo(User user) {
        return new AuthDtos.UserInfo(
                user.getId(),
                user.getEmail(),
                user.getNickname(),
                user.getAvatarUrl(),
                user.getBio(),
                Boolean.TRUE.equals(user.getIsGuest()),
                user.getCreatedAt()
        );
    }
}
