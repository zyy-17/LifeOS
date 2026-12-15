package com.lifeos.auth.controller;

import com.lifeos.auth.dto.AuthDtos;
import com.lifeos.auth.service.AuthService;
import com.lifeos.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthDtos.AuthResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest req) {
        return ApiResponse.ok(authService.register(req));
    }

    @PostMapping("/login")
    public ApiResponse<AuthDtos.AuthResponse> login(@Valid @RequestBody AuthDtos.LoginRequest req) {
        return ApiResponse.ok(authService.login(req));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        authService.logout();
        return ApiResponse.ok();
    }

    @PostMapping("/guest")
    public ApiResponse<AuthDtos.AuthResponse> createGuest() {
        return ApiResponse.ok(authService.createGuest());
    }

    @PostMapping("/guest/upgrade")
    public ApiResponse<AuthDtos.AuthResponse> upgradeGuest(@Valid @RequestBody AuthDtos.GuestUpgradeRequest req) {
        return ApiResponse.ok(authService.upgradeGuest(req));
    }
}
