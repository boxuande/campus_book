package com.bx.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 管理端数据概览返回体
 */
@Data
public class AdminStatsVO {

    /** 用户总数（未注销） */
    private long userTotal;

    /** 封禁中的用户数 */
    private long userBanned;

    /** 在售图书数 */
    private long bookOnSale;

    /** 已下架图书数 */
    private long bookOffline;

    /** 已售出图书数 */
    private long bookSold;

    /** 待付款订单数 */
    private long orderUnpaid;

    /** 待自提订单数 */
    private long orderToPickup;

    /** 已完成订单数 */
    private long orderFinished;

    /** 已取消订单数 */
    private long orderCancelled;

    /** 成交总额（已完成订单金额合计） */
    private BigDecimal turnover;

    /** 今日新增用户 */
    private long todayNewUsers;

    /** 今日新增订单 */
    private long todayNewOrders;

    /** 近 7 天每日新增趋势（按日期升序，缺数补零） */
    private List<DayTrend> trend;

    /**
     * 单日趋势项
     */
    @Data
    public static class DayTrend {

        /** 日期，MM-dd */
        private String date;

        /** 当日新增用户 */
        private long newUsers;

        /** 当日新增订单 */
        private long newOrders;
    }
}
