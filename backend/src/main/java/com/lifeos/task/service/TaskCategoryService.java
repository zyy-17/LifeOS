package com.lifeos.task.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lifeos.common.BusinessException;
import com.lifeos.security.CurrentUserUtil;
import com.lifeos.task.dto.TaskDtos;
import com.lifeos.task.entity.Task;
import com.lifeos.task.entity.TaskCategory;
import com.lifeos.task.mapper.TaskCategoryMapper;
import com.lifeos.task.mapper.TaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TaskCategoryService {
    private final TaskCategoryMapper categoryMapper;
    private final TaskMapper taskMapper;

    public TaskCategoryService(TaskCategoryMapper categoryMapper, TaskMapper taskMapper) {
        this.categoryMapper = categoryMapper;
        this.taskMapper = taskMapper;
    }

    public List<TaskCategory> list() {
        Long userId = CurrentUserUtil.requireUserId();
        return categoryMapper.selectList(new LambdaQueryWrapper<TaskCategory>()
                .eq(TaskCategory::getUserId, userId)
                .orderByAsc(TaskCategory::getSortOrder, TaskCategory::getId));
    }

    @Transactional
    public TaskCategory create(TaskDtos.CategoryRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        Long count = categoryMapper.selectCount(new LambdaQueryWrapper<TaskCategory>().eq(TaskCategory::getUserId, userId));
        TaskCategory c = new TaskCategory();
        c.setUserId(userId);
        c.setName(req.name().trim());
        c.setColor(req.color() == null || req.color().isBlank() ? "#3B82F6" : req.color().trim());
        c.setIsDefault(false);
        c.setSortOrder(count == null ? 0 : count.intValue());
        c.setCreatedAt(LocalDateTime.now());
        categoryMapper.insert(c);
        return c;
    }

    @Transactional
    public TaskCategory update(Long id, TaskDtos.CategoryRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        TaskCategory c = requireOwned(id, userId);
        c.setName(req.name().trim());
        if (req.color() != null && !req.color().isBlank()) {
            c.setColor(req.color().trim());
        }
        categoryMapper.updateById(c);
        return c;
    }

    @Transactional
    public void delete(Long id) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwned(id, userId);
        // BR-06: 删除分类时仅将关联任务 category_id 置 NULL，绝不连带删除任务
        taskMapper.update(null, new LambdaUpdateWrapper<Task>()
                .eq(Task::getUserId, userId)
                .eq(Task::getCategoryId, id)
                .set(Task::getCategoryId, null)
                .set(Task::getUpdatedAt, LocalDateTime.now()));
        categoryMapper.deleteById(id);
    }

    private TaskCategory requireOwned(Long id, Long userId) {
        TaskCategory c = categoryMapper.selectOne(new LambdaQueryWrapper<TaskCategory>()
                .eq(TaskCategory::getId, id)
                .eq(TaskCategory::getUserId, userId));
        if (c == null) {
            throw BusinessException.notFound("任务分类不存在");
        }
        return c;
    }
}
