package com.lifeos.task.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifeos.common.BusinessException;
import com.lifeos.security.CurrentUserUtil;
import com.lifeos.task.dto.TaskDtos;
import com.lifeos.task.entity.ChecklistTemplate;
import com.lifeos.task.mapper.ChecklistTemplateMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class ChecklistTemplateService {
    private final ChecklistTemplateMapper templateMapper;
    private final ObjectMapper objectMapper;

    public ChecklistTemplateService(ChecklistTemplateMapper templateMapper, ObjectMapper objectMapper) {
        this.templateMapper = templateMapper;
        this.objectMapper = objectMapper;
    }

    public List<TaskDtos.ChecklistTemplateView> list() {
        Long userId = CurrentUserUtil.requireUserId();
        return templateMapper.selectList(new LambdaQueryWrapper<ChecklistTemplate>()
                        .eq(ChecklistTemplate::getUserId, userId)
                        .orderByAsc(ChecklistTemplate::getSortOrder, ChecklistTemplate::getId))
                .stream()
                .map(this::toView)
                .toList();
    }

    @Transactional
    public TaskDtos.ChecklistTemplateView create(TaskDtos.ChecklistTemplateRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        Long count = templateMapper.selectCount(new LambdaQueryWrapper<ChecklistTemplate>().eq(ChecklistTemplate::getUserId, userId));
        LocalDateTime now = LocalDateTime.now();
        ChecklistTemplate tpl = new ChecklistTemplate();
        tpl.setUserId(userId);
        tpl.setName(req.name().trim());
        tpl.setItemsJson(serializeItems(req.items()));
        tpl.setIsDefault(false);
        tpl.setSortOrder(count == null ? 0 : count.intValue());
        tpl.setCreatedAt(now);
        tpl.setUpdatedAt(now);
        templateMapper.insert(tpl);
        return toView(tpl);
    }

    @Transactional
    public TaskDtos.ChecklistTemplateView update(Long id, TaskDtos.ChecklistTemplateRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        ChecklistTemplate tpl = requireOwned(id, userId);
        tpl.setName(req.name().trim());
        tpl.setItemsJson(serializeItems(req.items()));
        tpl.setUpdatedAt(LocalDateTime.now());
        templateMapper.updateById(tpl);
        return toView(tpl);
    }

    @Transactional
    public void delete(Long id) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwned(id, userId);
        templateMapper.deleteById(id);
    }

    public List<TaskDtos.ChecklistTemplateItem> getItemsForOwnedTemplate(Long templateId, Long userId) {
        ChecklistTemplate tpl = requireOwned(templateId, userId);
        return parseItems(tpl.getItemsJson());
    }

    private ChecklistTemplate requireOwned(Long id, Long userId) {
        ChecklistTemplate tpl = templateMapper.selectOne(new LambdaQueryWrapper<ChecklistTemplate>()
                .eq(ChecklistTemplate::getId, id)
                .eq(ChecklistTemplate::getUserId, userId));
        if (tpl == null) {
            throw BusinessException.notFound("必带清单模板不存在");
        }
        return tpl;
    }

    private String serializeItems(List<TaskDtos.ChecklistTemplateItem> items) {
        try {
            List<TaskDtos.ChecklistTemplateItem> cleaned = items.stream()
                    .filter(it -> it.itemName() != null && !it.itemName().isBlank())
                    .map(it -> new TaskDtos.ChecklistTemplateItem(
                            it.itemName().trim(),
                            it.locationHint() == null ? null : it.locationHint().trim()
                    ))
                    .toList();
            return objectMapper.writeValueAsString(cleaned);
        } catch (Exception e) {
            throw BusinessException.badRequest("模板明细序列化失败");
        }
    }

    private List<TaskDtos.ChecklistTemplateItem> parseItems(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private TaskDtos.ChecklistTemplateView toView(ChecklistTemplate tpl) {
        return new TaskDtos.ChecklistTemplateView(
                tpl.getId(),
                tpl.getName(),
                parseItems(tpl.getItemsJson()),
                Boolean.TRUE.equals(tpl.getIsDefault()),
                tpl.getSortOrder() == null ? 0 : tpl.getSortOrder()
        );
    }
}
