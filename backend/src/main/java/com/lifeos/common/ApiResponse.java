package com.lifeos.common;

import java.time.OffsetDateTime;
import java.time.ZoneId;

public record ApiResponse<T>(
        int code,
        String message,
        T data,
        String timestamp
) {
    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(200, "success", data, OffsetDateTime.now(SHANGHAI).toString());
    }

    public static ApiResponse<Void> ok() {
        return ok(null);
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return new ApiResponse<>(code, message, null, OffsetDateTime.now(SHANGHAI).toString());
    }
}
