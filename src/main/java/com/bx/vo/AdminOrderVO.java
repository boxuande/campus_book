package com.bx.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理端订单列表项返回体（买卖双方信息齐全，供纠纷处理）
 */
@Data
public class AdminOrderVO {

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

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime finishTime;

    private Long buyerId;

    private String buyerNickname;

    private Long sellerId;

    private String sellerNickname;
}
