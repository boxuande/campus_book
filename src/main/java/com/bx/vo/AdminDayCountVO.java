package com.bx.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 按天聚合计数返回体：趋势图用
 */
@Data
public class AdminDayCountVO {

    /** 日期 */
    private LocalDate date;

    /** 计数 */
    private Long cnt;
}
