package com.bx.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发送私信请求参数
 */
@Data
public class MessageSendDTO {

    @NotNull(message = "收件人不能为空")
    private Long toUserId;

    /** 关联图书（可空） */
    private Long bookId;

    @NotBlank(message = "消息内容不能为空")
    @Size(max = 500, message = "消息内容不能超过500字")
    private String content;
}
