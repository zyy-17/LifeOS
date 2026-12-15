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
class TaskChecklistAndFocusIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private FocusRecordMapper focusRecordMapper;

    @Test
    void tc03_focusStateMachinePauseExclusionAndOverdueCap() throws Exception {
        String token = registerFreshUser();
        MvcResult taskRes = mockMvc.perform(post("/api/v1/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "408 操作系统复习"))))
                .andExpect(status().isOk())
                .andReturn();
        long taskId = readData(taskRes).get("id").asLong();

        // 开启 25 分钟（1500s）专注
        MvcResult startRes = mockMvc.perform(post("/api/v1/focus-records/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("taskId", taskId, "plannedSec", 1500))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RUNNING"))
                .andReturn();
        long focusId = readData(startRes).get("id").asLong();

        // 单活跃会话防多开（409）
        mockMvc.perform(post("/api/v1/focus-records/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("plannedSec", 1500))))
                .andExpect(status().isConflict());

        // 不足 60 秒提前完成被拦截（422）
        mockMvc.perform(post("/api/v1/focus-records/" + focusId + "/complete")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnprocessableEntity());

        // 模拟已专注 120 秒后暂停，再恢复并完成（验证暂停不计入时长）
        focusRecordMapper.update(null, new LambdaUpdateWrapper<FocusRecord>()
                .eq(FocusRecord::getId, focusId)
                .set(FocusRecord::getLastResumedAt, LocalDateTime.now().minusSeconds(120)));

        MvcResult pauseRes = mockMvc.perform(post("/api/v1/focus-records/" + focusId + "/pause")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAUSED"))
                .andReturn();
        int accAfterPause = readData(pauseRes).get("accumulatedSec").asInt();
        assertThat(accAfterPause).isBetween(119, 125);

        mockMvc.perform(post("/api/v1/focus-records/" + focusId + "/resume")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RUNNING"));

        MvcResult completeRes = mockMvc.perform(post("/api/v1/focus-records/" + focusId + "/complete")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andReturn();
        assertThat(readData(completeRes).get("accumulatedSec").asInt()).isBetween(119, 130);

        // 模拟忘关浏览器超时 3 小时，调用 /active 自动按预设 1500 秒封顶结算
        MvcResult start2 = mockMvc.perform(post("/api/v1/focus-records/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("taskId", taskId, "plannedSec", 1500))))
                .andExpect(status().isOk())
                .andReturn();
        long focusId2 = readData(start2).get("id").asLong();

        focusRecordMapper.update(null, new LambdaUpdateWrapper<FocusRecord>()
                .eq(FocusRecord::getId, focusId2)
                .set(FocusRecord::getLastResumedAt, LocalDateTime.now().minusHours(3)));

        MvcResult activeAfterTimeout = mockMvc.perform(get("/api/v1/focus-records/active")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode activeData = readData(activeAfterTimeout);
        assertThat(activeData.get("active").isNull()).isTrue();
        assertThat(activeData.get("autoCompleted").get("status").asText()).isEqualTo("COMPLETED");
        assertThat(activeData.get("autoCompleted").get("accumulatedSec").asInt()).isEqualTo(1500);
    }

    @Test
    void tc08_taskChecklistTemplateApplyOverduePostponeAndIcsExport() throws Exception {
        String token = registerFreshUser();

        // 获取默认模板（含《考试必带》）
        MvcResult tplRes = mockMvc.perform(get("/api/v1/checklist-templates")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode templates = readData(tplRes);
        assertThat(templates.size()).isGreaterThanOrEqualTo(3);
        long examTplId = templates.get(0).get("id").asLong();
        String originalFirstHint = templates.get(0).get("items").get(0).get("locationHint").asText();

        // 创建今日考试任务并套用模板
        String today = LocalDate.now().toString();
        MvcResult taskRes = mockMvc.perform(post("/api/v1/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "英语六级考试",
                                "priority", "HIGH",
                                "dueDate", today
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long taskId = readData(taskRes).get("id").asLong();

        MvcResult applied = mockMvc.perform(post("/api/v1/tasks/" + taskId + "/checklist/apply-template/" + examTplId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode clItems = readData(applied);
        assertThat(clItems.size()).isGreaterThanOrEqualTo(3);
        long firstItemId = clItems.get(0).get("id").asLong();

        // 勾选第一项并改位置提示，确认原模板不被污染
        mockMvc.perform(patch("/api/v1/tasks/checklist/" + firstItemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "isChecked", true,
                                "locationHint", "已装进书包前袋"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isChecked").value(true));

        MvcResult tplCheck = mockMvc.perform(get("/api/v1/checklist-templates")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(readData(tplCheck).get(0).get("items").get(0).get("locationHint").asText()).isEqualTo(originalFirstHint);

        // 首页出现未勾满必带清单提醒
        mockMvc.perform(get("/api/v1/dashboard/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.todayChecklistAlerts[0].title").value("英语六级考试"));

        // 导出 .ics 校验符合 RFC 5545 且包含必带清单与新位置提示
        MvcResult icsRes = mockMvc.perform(get("/api/v1/tasks/" + taskId + "/export.ics")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String icsBody = icsRes.getResponse().getContentAsString();
        assertThat(icsBody).contains("BEGIN:VCALENDAR", "BEGIN:VEVENT", "SUMMARY:英语六级考试", "已装进书包前袋", "END:VCALENDAR");

        // 逾期任务一键顺延到今天
        mockMvc.perform(post("/api/v1/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "昨日遗留作业",
                                "dueDate", LocalDate.now().minusDays(1).toString()
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/tasks/overdue/postpone-today")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updatedCount").value(1));
    }

    private String registerFreshUser() throws Exception {
        String email = "tf_" + UUID.randomUUID().toString().substring(0, 8) + "@lifeos.test";
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "Pass12345",
                                "nickname", "测试用户"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return readData(res).get("token").asText();
    }

    private JsonNode readData(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
    }
}
