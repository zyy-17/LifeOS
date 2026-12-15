package com.lifeos;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndIsolationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void tc05_userDataIsolationAndTokenVersionRevocation() throws Exception {
        String emailA = "usera_" + UUID.randomUUID().toString().substring(0, 6) + "@lifeos.test";
        String emailB = "userb_" + UUID.randomUUID().toString().substring(0, 6) + "@lifeos.test";

        String tokenA = registerAndGetToken(emailA, "Pass12345", "用户A");
        String tokenB = registerAndGetToken(emailB, "Pass12345", "用户B");

        // 用户A创建任务与日记
        MvcResult taskRes = mockMvc.perform(post("/api/v1/tasks")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "A的私密任务",
                                "priority", "HIGH",
                                "dueDate", LocalDate.now().toString()
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long taskIdA = readData(taskRes).get("id").asLong();

        String today = LocalDate.now().toString();
        mockMvc.perform(put("/api/v1/journals/" + today)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "A的私密日记",
                                "contentHtml", "<p>仅A可见</p>",
                                "mood", "CALM"
                        ))))
                .andExpect(status().isOk());

        // 用户B尝试查、改、删用户A的任务必须被拦截
        mockMvc.perform(get("/api/v1/tasks/" + taskIdA)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/tasks/" + taskIdA)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 用户B查今天日记看不到A的日记
        MvcResult journalB = mockMvc.perform(get("/api/v1/journals/" + today)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(readData(journalB).isNull()).isTrue();

        // 用户A修改密码后旧Token立即返回401
        mockMvc.perform(put("/api/v1/users/me/password")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "oldPassword", "Pass12345",
                                "newPassword", "NewPass678"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isUnauthorized());

        // 用新密码登录成功，退出登录后再访问返回401
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", emailA, "password", "NewPass678"))))
                .andExpect(status().isOk())
                .andReturn();
        String newTokenA = readData(loginRes).get("token").asText();

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + newTokenA))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + newTokenA))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tc07_guestCreationPersistenceAndInPlaceUpgrade() throws Exception {
        MvcResult guestRes = mockMvc.perform(post("/api/v1/auth/guest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.isGuest").value(true))
                .andReturn();
        String guestToken = readData(guestRes).get("token").asText();
        long guestUserId = readData(guestRes).get("user").get("id").asLong();

        // 游客创建目标、阶段、任务、习惯和日记
        MvcResult gRes = mockMvc.perform(post("/api/v1/goals")
                        .header("Authorization", "Bearer " + guestToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "游客考研目标"))))
                .andExpect(status().isOk())
                .andReturn();
        long goalId = readData(gRes).get("id").asLong();

        MvcResult mRes = mockMvc.perform(post("/api/v1/goals/" + goalId + "/milestones")
                        .header("Authorization", "Bearer " + guestToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "基础复习阶段"))))
                .andExpect(status().isOk())
                .andReturn();
        long msId = readData(mRes).get("id").asLong();

        mockMvc.perform(post("/api/v1/tasks")
                        .header("Authorization", "Bearer " + guestToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "高数第一章习题",
                                "milestoneId", msId,
                                "dueDate", LocalDate.now().toString()
                        ))))
                .andExpect(status().isOk());

        // 原地绑定邮箱密码转正
        String upgradedEmail = "guest_up_" + UUID.randomUUID().toString().substring(0, 6) + "@lifeos.test";
        MvcResult upRes = mockMvc.perform(post("/api/v1/auth/guest/upgrade")
                        .header("Authorization", "Bearer " + guestToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", upgradedEmail,
                                "password", "Upgrade123",
                                "nickname", "已转正用户"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.isGuest").value(false))
                .andExpect(jsonPath("$.data.user.id").value(guestUserId))
                .andReturn();

        // 旧游客令牌已失效
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + guestToken))
                .andExpect(status().isUnauthorized());

        // 用新邮箱重新登录，目标-阶段-任务全部100%保留
        MvcResult relogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", upgradedEmail, "password", "Upgrade123"))))
                .andExpect(status().isOk())
                .andReturn();
        String formalToken = readData(relogin).get("token").asText();

        mockMvc.perform(get("/api/v1/goals/" + goalId)
                        .header("Authorization", "Bearer " + formalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("游客考研目标"))
                .andExpect(jsonPath("$.data.totalValidTasks").value(1));
    }

    @Test
    void tc09_loginErrorMessagesAndDuplicateEmailRegistrationBlocked() throws Exception {
        String email = "dup_" + UUID.randomUUID().toString().substring(0, 6) + "@lifeos.test";

        // 1. 登录不存在的账号：返回 401 且明确提示未注册
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "Pass12345"
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("尚未注册")));

        // 2. 正常注册后，用错误密码登录：返回 401 且明确提示密码错误
        registerAndGetToken(email, "Pass12345", "测试用户");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "WrongPass999"
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("密码错误")));

        // 3. 使用已存在邮箱（含大小写差异）再次注册：返回 409 且明确提示已被注册
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email.toUpperCase(),
                                "password", "AnotherPass123",
                                "nickname", "重复注册用户"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("已被注册")));
    }

    private String registerAndGetToken(String email, String password, String nickname) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password,
                                "nickname", nickname
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return readData(res).get("token").asText();
    }

    private JsonNode readData(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
    }
}
