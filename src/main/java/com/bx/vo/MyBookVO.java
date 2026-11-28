package com.bx.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 我发布的图书返回体（在 BookVO 基础上加状态文字）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MyBookVO extends BookVO {

    /** 状态:0已下架/1在售中/2已售出 */
    private Integer status;

    /** 状态文字:已下架/在售中/已售出 */
    private String statusText;
}
