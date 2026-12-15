package com.lifeos.config;

import com.lifeos.common.ApiResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
public class HealthAndSpaController {

    @GetMapping("/api/v1/health")
    @ResponseBody
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok(Map.of(
                "status", "UP",
                "app", "LifeOS",
                "version", "1.0.1"
        ));
    }

    @GetMapping(value = {
            "/login",
            "/register",
            "/dashboard",
            "/planner/tasks",
            "/planner/calendar",
            "/planner/focus",
            "/goals",
            "/goals/{id:\\d+}",
            "/habits",
            "/journal",
            "/insights",
            "/profile"
    })
    public String forwardSpa() {
        return "forward:/index.html";
    }
}
