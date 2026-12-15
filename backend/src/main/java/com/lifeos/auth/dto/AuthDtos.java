package com.lifeos.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "邮箱不能为空")
            @Email(message = "邮箱格式不正确")
            String email,
            @NotBlank(message = "密码不能为空")
            @Size(min = 8, max = 64, message = "密码长度须在 8 到 64 位之间")
            String password,
            @NotBlank(message = "昵称不能为空")
            @Size(max = 60, message = "昵称不能超过 60 字")
            String nickname
    ) {}

    public record LoginRequest(
            @NotBlank(message = "邮箱不能为空")
            @Email(message = "邮箱格式不正确")
            String email,
            @NotBlank(message = "密码不能为空")
            String password
    ) {}

    public record GuestUpgradeRequest(
            @NotBlank(message = "邮箱不能为空")
            @Email(message = "邮箱格式不正确")
            String email,
            @NotBlank(message = "密码不能为空")
            @Size(min = 8, max = 64, message = "密码长度须在 8 到 64 位之间")
            String password,
            @Size(max = 60, message = "昵称不能超过 60 字")
            String nickname
    ) {}

    public record UserInfo(
            Long id,
            String email,
            String nickname,
            String avatarUrl,
            String bio,
            boolean isGuest,
            LocalDateTime createdAt
    ) {}

    public record AuthResponse(
            String token,
            UserInfo user
    ) {}
}
