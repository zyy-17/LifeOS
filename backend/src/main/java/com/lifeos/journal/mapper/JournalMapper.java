package com.lifeos.journal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lifeos.journal.entity.Journal;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface JournalMapper extends BaseMapper<Journal> {
}
