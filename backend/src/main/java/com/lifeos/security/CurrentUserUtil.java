package com.lifeos.security;

import com.lifeos.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUserUtil {
    private CurrentUserUtil() {}

    public static SecurityUser requireUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof SecurityUser user)) {
            throw BusinessException.unauthorized("未登录或登录已失效");
        }
        return user;
    }

    public static Long requireUserId() {
        return requireUser().userId();
    }
}
