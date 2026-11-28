package com.bx.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 我的订单列表项返回体
 */
@Data
public class OrderVO {

    /** 订单id */
    private Long id;

    private String orderNo;

    private Long bookId;

    private String bookTitle;

    private String bookCoverImg;

    private BigDecimal amount;

    /** 订单状态码 */
    private Integer status;

    /** 状态文字 */
    private String statusText;

    /** 取货码（卖家列表页展示用） */
    private String pickupCode;

    private LocalDateTime createTime;

    /** 对方昵称（我买到的=卖家昵称；我卖出的=买家昵称） */
    private String counterpartyNickname;
}
