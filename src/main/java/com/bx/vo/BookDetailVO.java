package com.bx.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 图书详情返回体（在 BookVO 基础上扩展）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BookDetailVO extends BookVO {

    /** 图书描述 */
    private String description;

    /** 原价 */
    private BigDecimal originalPrice;

    /** 状态:0下架,1在售,2已售出 */
    private Integer status;

    /** 卖家电话（仅登录用户可见，未登录为 null） */
    private String sellerPhone;
}
