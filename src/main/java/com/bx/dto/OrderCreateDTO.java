package com.bx.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 下单请求参数
 */
@Data
public class OrderCreateDTO {

    @NotNull(message = "商品id不能为空")
    private Long bookId;

    @Size(max = 200, message = "备注不能超过200字")
    private String remark;
}
