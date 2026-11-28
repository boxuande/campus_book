package com.bx.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理端图书列表项返回体（含全部状态 + 卖家昵称）
 */
@Data
public class AdminBookVO {

    private Long id;

    private String title;

    private String description;

    private BigDecimal price;

    private BigDecimal originalPrice;

    private String coverImg;

    private String category;

    private Long sellerId;

    private String sellerNickname;

    /** 状态:0下架,1在售,2已售出 */
    private Integer status;

    /** 状态文字 */
    private String statusText;

    private Integer viewCount;

    private LocalDateTime createTime;
}
