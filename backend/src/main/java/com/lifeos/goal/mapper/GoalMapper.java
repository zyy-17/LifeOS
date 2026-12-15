package com.lifeos.goal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lifeos.goal.entity.Goal;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GoalMapper extends BaseMapper<Goal> {
}
