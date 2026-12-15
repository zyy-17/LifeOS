package com.lifeos.security;

public record SecurityUser(
        Long userId,
        String email,
        String nickname,
        boolean guest,
        int tokenVersion
) {
}
