package com.bx.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bx.entity.Book;
import org.apache.ibatis.annotations.Mapper;

/**
 * 图书 Mapper
 */
@Mapper
public interface BookMapper extends BaseMapper<Book> {
}
