package com.bx.vo;

import lombok.Data;

/**
 * 聚合计数返回体：按状态分组等
 */
@Data
public class AdminCountVO {

    /** 分组键：状态码 */
    private Integer status;

    /** 计数 */
    private Long cnt;
}
