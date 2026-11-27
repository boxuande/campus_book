package com.bx.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 图书列表查询参数
 */
@Data
public class BookQueryDTO {

    /** 页码，默认1 */
    private Integer pageNum = 1;

    /** 每页条数，默认12，最大50 */
    private Integer pageSize = 12;

    /** 关键词，模糊匹配 title 和 description */
    private String keyword;

    /** 分类，精确匹配 */
    private String category;

    /** 最低价（含） */
    private BigDecimal minPrice;

    /** 最高价（含） */
    private BigDecimal maxPrice;

    /** 排序:newest/price_asc/price_desc，默认newest */
    private String sortBy;
}
