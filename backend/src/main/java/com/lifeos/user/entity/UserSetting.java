package com.lifeos.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("user_settings")
public class UserSetting {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String themeMode;
    private Integer focusDefaultMin;
    private Integer shortBreakMin;
    private Integer longBreakMin;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getThemeMode() { return themeMode; }
    public void setThemeMode(String themeMode) { this.themeMode = themeMode; }
    public Integer getFocusDefaultMin() { return focusDefaultMin; }
    public void setFocusDefaultMin(Integer focusDefaultMin) { this.focusDefaultMin = focusDefaultMin; }
    public Integer getShortBreakMin() { return shortBreakMin; }
    public void setShortBreakMin(Integer shortBreakMin) { this.shortBreakMin = shortBreakMin; }
    public Integer getLongBreakMin() { return longBreakMin; }
    public void setLongBreakMin(Integer longBreakMin) { this.longBreakMin = longBreakMin; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
