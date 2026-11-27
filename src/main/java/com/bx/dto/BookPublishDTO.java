package com.bx.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 图书发布请求参数
 */
@Data
public class BookPublishDTO {

    @NotBlank(message = "书名不能为空")
    @Size(max = 100, message = "书名不能超过100字")
    private String title;

    @Size(max = 500, message = "描述不能超过500字")
    private String description;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于0")
    private BigDecimal price;

    @DecimalMin(value = "0.01", message = "原价必须大于0")
    private BigDecimal originalPrice;

    @NotBlank(message = "封面图片不能为空")
    private String coverImg;

    @NotBlank(message = "分类不能为空")
    private String category;
}
