package com.bx.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 图书编辑请求参数（部分更新，只处理非 null 字段）
 */
@Data
public class BookUpdateDTO {

    @Size(max = 100, message = "书名不能超过100字")
    private String title;

    @Size(max = 500, message = "描述不能超过500字")
    private String description;

    @DecimalMin(value = "0.01", message = "价格必须大于0")
    private BigDecimal price;

    @DecimalMin(value = "0.01", message = "原价必须大于0")
    private BigDecimal originalPrice;

    private String coverImg;

    private String category;
}
