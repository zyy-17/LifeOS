package com.lifeos.user.controller;

import com.lifeos.auth.dto.AuthDtos;
import com.lifeos.common.ApiResponse;
import com.lifeos.user.dto.UserDtos;
import com.lifeos.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ApiResponse<AuthDtos.UserInfo> getMe() {
        return ApiResponse.ok(userService.getMe());
    }

    @PutMapping("/me")
    public ApiResponse<AuthDtos.UserInfo> updateProfile(@Valid @RequestBody UserDtos.UpdateProfileRequest req) {
        return ApiResponse.ok(userService.updateProfile(req));
    }

    @PutMapping("/me/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody UserDtos.ChangePasswordRequest req) {
        userService.changePassword(req);
        return ApiResponse.ok();
    }

    @PostMapping("/me/avatar")
    public ApiResponse<AuthDtos.UserInfo> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(userService.uploadAvatar(file));
    }

    @GetMapping("/me/settings")
    public ApiResponse<UserDtos.UserSettingsDto> getSettings() {
        return ApiResponse.ok(userService.getSettings());
    }

    @PutMapping("/me/settings")
    public ApiResponse<UserDtos.UserSettingsDto> updateSettings(@Valid @RequestBody UserDtos.UserSettingsDto req) {
        return ApiResponse.ok(userService.updateSettings(req));
    }

    @GetMapping("/me/export")
    public ApiResponse<Map<String, Object>> exportAll() {
        return ApiResponse.ok(userService.exportAllData());
    }
}
