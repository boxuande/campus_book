package com.bx.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bx.entity.Message;
import org.apache.ibatis.annotations.Mapper;

/**
 * 私信 Mapper
 */
@Mapper
public interface MessageMapper extends BaseMapper<Message> {
}
