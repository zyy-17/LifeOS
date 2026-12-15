package com.lifeos.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lifeos.auth.dto.AuthDtos;
import com.lifeos.auth.service.AuthService;
import com.lifeos.common.BusinessException;
import com.lifeos.common.ImageUploadValidator;
import com.lifeos.focus.entity.FocusRecord;
import com.lifeos.focus.mapper.FocusRecordMapper;
import com.lifeos.goal.entity.Goal;
import com.lifeos.goal.entity.GoalMilestone;
import com.lifeos.goal.mapper.GoalMapper;
import com.lifeos.goal.mapper.GoalMilestoneMapper;
import com.lifeos.habit.entity.Habit;
import com.lifeos.habit.entity.HabitRecord;
import com.lifeos.habit.mapper.HabitMapper;
import com.lifeos.habit.mapper.HabitRecordMapper;
import com.lifeos.journal.entity.Journal;
import com.lifeos.journal.mapper.JournalMapper;
import com.lifeos.security.CurrentUserUtil;
import com.lifeos.task.entity.ChecklistTemplate;
import com.lifeos.task.entity.Task;
import com.lifeos.task.entity.TaskCategory;
import com.lifeos.task.entity.TaskChecklistItem;
import com.lifeos.task.mapper.ChecklistTemplateMapper;
import com.lifeos.task.mapper.TaskCategoryMapper;
import com.lifeos.task.mapper.TaskChecklistItemMapper;
import com.lifeos.task.mapper.TaskMapper;
import com.lifeos.user.dto.UserDtos;
import com.lifeos.user.entity.User;
import com.lifeos.user.entity.UserSetting;
import com.lifeos.user.mapper.UserMapper;
import com.lifeos.user.mapper.UserSettingMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
public class UserService {
    private static final Set<String> VALID_THEMES = Set.of("LIGHT", "DARK", "SYSTEM");

    private final UserMapper userMapper;
    private final UserSettingMapper userSettingMapper;
    private final TaskCategoryMapper taskCategoryMapper;
    private final GoalMapper goalMapper;
    private final GoalMilestoneMapper milestoneMapper;
    private final TaskMapper taskMapper;
    private final TaskChecklistItemMapper taskChecklistItemMapper;
    private final ChecklistTemplateMapper checklistTemplateMapper;
    private final FocusRecordMapper focusRecordMapper;
    private final HabitMapper habitMapper;
    private final HabitRecordMapper habitRecordMapper;
    private final JournalMapper journalMapper;
    private final PasswordEncoder passwordEncoder;
    private final ImageUploadValidator imageUploadValidator;

    public UserService(
            UserMapper userMapper,
            UserSettingMapper userSettingMapper,
            TaskCategoryMapper taskCategoryMapper,
            GoalMapper goalMapper,
            GoalMilestoneMapper milestoneMapper,
            TaskMapper taskMapper,
            TaskChecklistItemMapper taskChecklistItemMapper,
            ChecklistTemplateMapper checklistTemplateMapper,
            FocusRecordMapper focusRecordMapper,
            HabitMapper habitMapper,
            HabitRecordMapper habitRecordMapper,
            JournalMapper journalMapper,
            PasswordEncoder passwordEncoder,
            ImageUploadValidator imageUploadValidator
    ) {
        this.userMapper = userMapper;
        this.userSettingMapper = userSettingMapper;
        this.taskCategoryMapper = taskCategoryMapper;
        this.goalMapper = goalMapper;
        this.milestoneMapper = milestoneMapper;
        this.taskMapper = taskMapper;
        this.taskChecklistItemMapper = taskChecklistItemMapper;
        this.checklistTemplateMapper = checklistTemplateMapper;
        this.focusRecordMapper = focusRecordMapper;
        this.habitMapper = habitMapper;
        this.habitRecordMapper = habitRecordMapper;
        this.journalMapper = journalMapper;
        this.passwordEncoder = passwordEncoder;
        this.imageUploadValidator = imageUploadValidator;
    }

    public AuthDtos.UserInfo getMe() {
        User user = requireCurrentUser();
        return AuthService.toUserInfo(user);
    }

    @Transactional
    public AuthDtos.UserInfo updateProfile(UserDtos.UpdateProfileRequest req) {
        User user = requireCurrentUser();
        user.setNickname(req.nickname().trim());
        user.setBio(req.bio() == null ? null : req.bio().trim());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return AuthService.toUserInfo(user);
    }

    @Transactional
    public void changePassword(UserDtos.ChangePasswordRequest req) {
        User user = requireCurrentUser();
        if (Boolean.TRUE.equals(user.getIsGuest())) {
            throw BusinessException.badRequest("游客账号请使用「升级为正式账号」功能设置密码");
        }
        if (user.getPasswordHash() == null || !passwordEncoder.matches(req.oldPassword(), user.getPasswordHash())) {
            throw BusinessException.badRequest("原密码不正确");
        }
        AuthService.validatePasswordStrength(req.newPassword());
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setTokenVersion((user.getTokenVersion() == null ? 1 : user.getTokenVersion()) + 1);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Transactional
    public AuthDtos.UserInfo uploadAvatar(MultipartFile file) {
        User user = requireCurrentUser();
        String url = imageUploadValidator.saveAvatar(file);
        user.setAvatarUrl(url);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return AuthService.toUserInfo(user);
    }

    public UserDtos.UserSettingsDto getSettings() {
        Long userId = CurrentUserUtil.requireUserId();
        UserSetting setting = getOrCreateSetting(userId);
        return toDto(setting);
    }

    @Transactional
    public UserDtos.UserSettingsDto updateSettings(UserDtos.UserSettingsDto req) {
        Long userId = CurrentUserUtil.requireUserId();
        UserSetting setting = getOrCreateSetting(userId);
        if (req.themeMode() != null) {
            String theme = req.themeMode().toUpperCase();
            if (!VALID_THEMES.contains(theme)) {
                throw BusinessException.badRequest("主题模式仅支持 LIGHT、DARK、SYSTEM");
            }
            setting.setThemeMode(theme);
        }
        if (req.focusDefaultMin() != null) setting.setFocusDefaultMin(req.focusDefaultMin());
        if (req.shortBreakMin() != null) setting.setShortBreakMin(req.shortBreakMin());
        if (req.longBreakMin() != null) setting.setLongBreakMin(req.longBreakMin());
        setting.setUpdatedAt(LocalDateTime.now());
        userSettingMapper.updateById(setting);
        return toDto(setting);
    }

    public Map<String, Object> exportAllData() {
        Long userId = CurrentUserUtil.requireUserId();
        User user = requireCurrentUser();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("exportVersion", "1.0");
        payload.put("exportedAt", OffsetDateTime.now(ZoneId.of("Asia/Shanghai")).toString());
        payload.put("profile", AuthService.toUserInfo(user));
        payload.put("settings", getSettings());
        payload.put("categories", taskCategoryMapper.selectList(new LambdaQueryWrapper<TaskCategory>().eq(TaskCategory::getUserId, userId)));
        payload.put("goals", goalMapper.selectList(new LambdaQueryWrapper<Goal>().eq(Goal::getUserId, userId)));
        payload.put("goalMilestones", milestoneMapper.selectList(new LambdaQueryWrapper<GoalMilestone>().eq(GoalMilestone::getUserId, userId)));
        payload.put("tasks", taskMapper.selectList(new LambdaQueryWrapper<Task>().eq(Task::getUserId, userId)));
        payload.put("taskChecklistItems", taskChecklistItemMapper.selectList(new LambdaQueryWrapper<TaskChecklistItem>().eq(TaskChecklistItem::getUserId, userId)));
        payload.put("checklistTemplates", checklistTemplateMapper.selectList(new LambdaQueryWrapper<ChecklistTemplate>().eq(ChecklistTemplate::getUserId, userId)));
        payload.put("focusRecords", focusRecordMapper.selectList(new LambdaQueryWrapper<FocusRecord>().eq(FocusRecord::getUserId, userId)));
        payload.put("habits", habitMapper.selectList(new LambdaQueryWrapper<Habit>().eq(Habit::getUserId, userId)));
        payload.put("habitRecords", habitRecordMapper.selectList(new LambdaQueryWrapper<HabitRecord>().eq(HabitRecord::getUserId, userId)));
        payload.put("journals", journalMapper.selectList(new LambdaQueryWrapper<Journal>().eq(Journal::getUserId, userId)));
        return payload;
    }

    private User requireCurrentUser() {
        User user = userMapper.selectById(CurrentUserUtil.requireUserId());
        if (user == null) {
            throw BusinessException.unauthorized("用户不存在");
        }
        return user;
    }

    private UserSetting getOrCreateSetting(Long userId) {
        UserSetting setting = userSettingMapper.selectOne(new LambdaQueryWrapper<UserSetting>().eq(UserSetting::getUserId, userId));
        if (setting == null) {
            setting = new UserSetting();
            setting.setUserId(userId);
            setting.setThemeMode("SYSTEM");
            setting.setFocusDefaultMin(25);
            setting.setShortBreakMin(5);
            setting.setLongBreakMin(15);
            setting.setUpdatedAt(LocalDateTime.now());
            userSettingMapper.insert(setting);
        }
        return setting;
    }

    private UserDtos.UserSettingsDto toDto(UserSetting s) {
        return new UserDtos.UserSettingsDto(s.getThemeMode(), s.getFocusDefaultMin(), s.getShortBreakMin(), s.getLongBreakMin());
    }
}
