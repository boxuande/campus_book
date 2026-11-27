package com.bx.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bx.entity.Book;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 图书 Mapper
 */
@Mapper
public interface BookMapper extends BaseMapper<Book> {

    /** 查看量自增（原子 UPDATE，不走 select-then-update） */
    @Update("UPDATE book SET view_count = view_count + 1 WHERE id = #{id} AND deleted = 0")
    int incrementViewCount(@Param("id") Long id);

    /**
     * 乐观锁扣减商品：仅 status=1(在售) 且 version 未被并发修改时才成功
     * 受影响行数 0 = 被抢先或状态已变化
     */
    @Update("UPDATE book SET status = 2, version = version + 1 " +
            "WHERE id = #{bookId} AND status = 1 AND version = #{version} AND deleted = 0")
    int markSoldWithLock(@Param("bookId") Long bookId, @Param("version") Integer version);

    /** 取消订单后释放商品回在售（仅已售状态可回转，幂等） */
    @Update("UPDATE book SET status = 1, version = version + 1 " +
            "WHERE id = #{bookId} AND status = 2 AND deleted = 0")
    int releaseToSelling(@Param("bookId") Long bookId);
}
