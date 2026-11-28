package com.bx.mapper;

import com.bx.vo.AdminCountVO;
import com.bx.vo.AdminDayCountVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

/**
 * 管理端统计 Mapper（聚合 SQL，供 AdminService 使用）
 */
@Mapper
public interface AdminMapper {

    @Select("""
            SELECT status, COUNT(*) AS cnt FROM book WHERE deleted = 0 GROUP BY status
            """)
    List<AdminCountVO> countBookByStatus();

    @Select("""
            SELECT status, COUNT(*) AS cnt FROM orders GROUP BY status
            """)
    List<AdminCountVO> countOrderByStatus();

    @Select("""
            SELECT COUNT(*) FROM user WHERE deleted = 0
            """)
    long countUsers();

    @Select("""
            SELECT COUNT(*) FROM user WHERE deleted = 0 AND status = 0
            """)
    long countBannedUsers();

    @Select("""
            SELECT COALESCE(SUM(amount), 0) FROM orders WHERE status = 2
            """)
    BigDecimal sumTurnover();

    @Select("""
            SELECT COUNT(*) FROM user
            WHERE deleted = 0 AND create_time >= CURDATE()
            """)
    long countTodayNewUsers();

    @Select("""
            SELECT COUNT(*) FROM orders WHERE create_time >= CURDATE()
            """)
    long countTodayNewOrders();

    @Select("""
            SELECT DATE(create_time) AS date, COUNT(*) AS cnt FROM user
            WHERE deleted = 0 AND create_time >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)
            GROUP BY DATE(create_time)
            """)
    List<AdminDayCountVO> countUserByDay();

    @Select("""
            SELECT DATE(create_time) AS date, COUNT(*) AS cnt FROM orders
            WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)
            GROUP BY DATE(create_time)
            """)
    List<AdminDayCountVO> countOrderByDay();
}
