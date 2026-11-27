package com.bx.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 图书列表项返回体
 */
@Data
public class BookVO {

    private Long id;

    private String title;

    private BigDecimal price;

    private String coverImg;

    private String category;

    private Integer viewCount;

    private LocalDateTime createTime;

    private Long sellerId;

    private String sellerNickname;

    private String sellerAvatar;
}
