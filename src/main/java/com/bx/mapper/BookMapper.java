package com.bx.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bx.entity.Book;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

/**
 * 图书 Mapper
 */
@Mapper
public interface BookMapper extends BaseMapper<Book> {

    /** 查看量自增（原子 UPDATE，不走 select-then-update） */
    @Update("UPDATE book SET view_count = view_count + 1 WHERE id = #{id} AND deleted = 0")
    int incrementViewCount(@org.apache.ibatis.annotations.Param("id") Long id);
}
