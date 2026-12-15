package com.lifeos.user.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class UserDtos {
    private UserDtos() {}

    public record UpdateProfileRequest(
            @NotBlank(message = "昵称不能为空")
            @Size(max = 60, message = "昵称不能超过 60 字")
            String nickname,
            @Size(max = 300, message = "简介不能超过 300 字")
            String bio
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "原密码不能为空")
            String oldPassword,
            @NotBlank(message = "新密码不能为空")
            @Size(min = 8, max = 64, message = "新密码长度须在 8 到 64 位之间")
            String newPassword
    ) {}

    public record UserSettingsDto(
            String themeMode,
            @Min(value = 1, message = "专注时长至少 1 分钟")
            @Max(value = 180, message = "专注时长不能超过 180 分钟")
            Integer focusDefaultMin,
            @Min(value = 1, message = "短休息至少 1 分钟")
            @Max(value = 60, message = "短休息不能超过 60 分钟")
            Integer shortBreakMin,
            @Min(value = 1, message = "长休息至少 1 分钟")
            @Max(value = 90, message = "长休息不能超过 90 分钟")
            Integer longBreakMin
    ) {}
}
