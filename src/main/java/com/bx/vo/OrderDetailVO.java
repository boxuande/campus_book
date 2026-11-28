package com.bx.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单详情返回体
 */
@Data
public class OrderDetailVO {

    private String orderNo;

    private BigDecimal amount;

    /** 订单状态码:0待付款,1待自提,2已完成,3已取消 */
    private Integer status;

    /** 状态文字（来自 OrderStatus.desc） */
    private String statusText;

    /** 取货码（买卖双方可见） */
    private String pickupCode;

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime finishTime;

    // ---- 商品信息 ----
    private Long bookId;

    private String bookTitle;

    private String bookCoverImg;

    // ---- 买家 ----
    private Long buyerId;

    private String buyerNickname;

    /** 买家电话（用于买卖双方联系） */
    private String buyerPhone;

    // ---- 卖家 ----
    private Long sellerId;

    private String sellerNickname;

    /** 卖家电话（用于买卖双方联系） */
    private String sellerPhone;
}
