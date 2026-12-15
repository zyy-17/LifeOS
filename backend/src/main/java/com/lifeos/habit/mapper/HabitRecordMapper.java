package com.lifeos.habit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lifeos.habit.entity.HabitRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface HabitRecordMapper extends BaseMapper<HabitRecord> {
}
