package com.lifeos;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifeos.focus.entity.FocusRecord;
import com.lifeos.focus.mapper.FocusRecordMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GoalHabitJournalInsightIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private FocusRecordMapper focusRecordMapper;

    @Test
    void tc01_goalMilestoneProgressExcludeCancelledEmptyWarningAndUnbindOnDelete() throws Exception {
        String token = registerFreshUser();
        MvcResult goalRes = mockMvc.perform(post("/api/v1/goals")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "2028计算机考研"))))
                .andExpect(status().isOk())
                .andReturn();
        long goalId = readData(goalRes).get("id").asLong();

        long ms1 = readData(mockMvc.perform(post("/api/v1/goals/" + goalId + "/milestones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "阶段1：数学基础"))))
                .andExpect(status().isOk()).andReturn()).get("id").asLong();

        mockMvc.perform(post("/api/v1/goals/" + goalId + "/milestones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "阶段2：408一轮"))))
                .andExpect(status().isOk());

        long t1 = createMilestoneTask(token, ms1, "高数上册");
        long t2 = createMilestoneTask(token, ms1, "高数下册");
        long t3 = createMilestoneTask(token, ms1, "线性代数");

        // 完成 1 项 -> 1/3 = 33%
        mockMvc.perform(patch("/api/v1/tasks/" + t1 + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "DONE"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/goals/" + goalId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progressPercent").value(33))
                .andExpect(jsonPath("$.data.hasEmptyMilestone").value(true));

        // 取消 1 项 -> 1/2 = 50%（剔除已取消任务）
        mockMvc.perform(patch("/api/v1/tasks/" + t2 + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CANCELLED"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/goals/" + goalId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progressPercent").value(50))
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        // 删除阶段 1，任务 t1/t2/t3 必须保留且 milestoneId 置空
        mockMvc.perform(delete("/api/v1/goal-milestones/" + ms1).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        MvcResult t3After = mockMvc.perform(get("/api/v1/tasks/" + t3).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(readData(t3After).get("milestoneId").isNull()).isTrue();
    }

    @Test
    void tc02_habitDuplicateCheckInPreventionUndoAndSoftDelete() throws Exception {
        String token = registerFreshUser();
        MvcResult hRes = mockMvc.perform(post("/api/v1/habits")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "每日阅读30分钟",
                                "freqType", "DAILY",
                                "startDate", LocalDate.now().minusDays(3).toString()
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long habitId = readData(hRes).get("id").asLong();

        // 当天打卡成功
        mockMvc.perform(post("/api/v1/habits/" + habitId + "/check-in")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkedToday").value(true))
                .andExpect(jsonPath("$.data.currentStreak").value(1));

        // 同一天再次打卡返回 409
        mockMvc.perform(post("/api/v1/habits/" + habitId + "/check-in")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        // 取消当天打卡后 streak 回退为 0
        mockMvc.perform(delete("/api/v1/habits/" + habitId + "/check-in")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkedToday").value(false))
                .andExpect(jsonPath("$.data.currentStreak").value(0));

        // 重新打卡后逻辑删除，验证活跃列表消失但历史打卡保留在 Insights 统计中
        mockMvc.perform(post("/api/v1/habits/" + habitId + "/check-in")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/habits/" + habitId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/habits").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(get("/api/v1/insights/summary?range=7d").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.habits.totalCheckinsInRange").value(1));
    }

    @Test
    void tc04_journalXssSanitizationAndPersistence() throws Exception {
        String token = registerFreshUser();
        String today = LocalDate.now().toString();
        String maliciousHtml = "<h2>今日总结</h2><p><strong>完成核心模块</strong></p><script>alert('xss')</script><img src=x onerror=alert(1)>";

        mockMvc.perform(put("/api/v1/journals/" + today)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "周日复盘",
                                "contentHtml", maliciousHtml,
                                "gains", "理清了状态机",
                                "shortcomings", "晚睡了半小时",
                                "tomorrowPlan", "写前端页面",
                                "mood", "HAPPY"
                        ))))
                .andExpect(status().isOk());

        MvcResult getRes = mockMvc.perform(get("/api/v1/journals/" + today)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gains").value("理清了状态机"))
                .andReturn();
        String cleanHtml = readData(getRes).get("contentHtml").asText();
        assertThat(cleanHtml).contains("今日总结", "<strong>完成核心模块</strong>");
        assertThat(cleanHtml).doesNotContain("<script", "onerror", "<img");
    }

    @Test
    void tc06_insightsAccuracyAndFullJsonExport() throws Exception {
        String token = registerFreshUser();
        String today = LocalDate.now().toString();

        // 创建 2 个任务，完成 1 个
        long t1 = readData(mockMvc.perform(post("/api/v1/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "任务1", "dueDate", today))))
                .andExpect(status().isOk()).andReturn()).get("id").asLong();
        mockMvc.perform(post("/api/v1/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "任务2", "dueDate", today))))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/tasks/" + t1 + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "DONE"))))
                .andExpect(status().isOk());

        // 完成 1 条 15 分钟（900s）专注，再取消 1 条 5 分钟专注
        long f1 = readData(mockMvc.perform(post("/api/v1/focus-records/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("taskId", t1, "plannedSec", 1500))))
                .andExpect(status().isOk()).andReturn()).get("id").asLong();
        focusRecordMapper.update(null, new LambdaUpdateWrapper<FocusRecord>()
                .eq(FocusRecord::getId, f1)
                .set(FocusRecord::getLastResumedAt, LocalDateTime.now().minusSeconds(900)));
        mockMvc.perform(post("/api/v1/focus-records/" + f1 + "/complete")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        long f2 = readData(mockMvc.perform(post("/api/v1/focus-records/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("plannedSec", 1500))))
                .andExpect(status().isOk()).andReturn()).get("id").asLong();
        focusRecordMapper.update(null, new LambdaUpdateWrapper<FocusRecord>()
                .eq(FocusRecord::getId, f2)
                .set(FocusRecord::getLastResumedAt, LocalDateTime.now().minusSeconds(300)));
        mockMvc.perform(post("/api/v1/focus-records/" + f2 + "/cancel")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // 验证 Insights 精确一致（专注仅 15 分钟，任务完成率 50%）
        mockMvc.perform(get("/api/v1/insights/summary?range=7d")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tasks.totalTasks").value(2))
                .andExpect(jsonPath("$.data.tasks.completedTasks").value(1))
                .andExpect(jsonPath("$.data.tasks.completionRate").value(50))
                .andExpect(jsonPath("$.data.focus.sessionCount").value(1))
                .andExpect(jsonPath("$.data.focus.totalFocusMin").value(15));

        // 验证全量结构化 JSON 导出（不含 passwordHash）
        MvcResult exp = mockMvc.perform(get("/api/v1/users/me/export")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.exportVersion").value("1.0"))
                .andReturn();
        assertThat(exp.getResponse().getContentAsString()).doesNotContain("passwordHash");
    }

    private long createMilestoneTask(String token, long msId, String title) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", title, "milestoneId", msId))))
                .andExpect(status().isOk())
                .andReturn();
        return readData(res).get("id").asLong();
    }

    private String registerFreshUser() throws Exception {
        String email = "ghj_" + UUID.randomUUID().toString().substring(0, 8) + "@lifeos.test";
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "Pass12345",
                                "nickname", "综合测试用户"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return readData(res).get("token").asText();
    }

    private JsonNode readData(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
    }
}
