package com.bx.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 私信返回体
 */
@Data
public class MessageVO {

    private Long id;

    private String content;

    private Long bookId;

    /** 是否已读 */
    private Integer isRead;

    private LocalDateTime createTime;

    private Long fromUserId;

    private Long toUserId;

    /** 是否为当前登录用户发出的消息（后端计算，不入库） */
    private Boolean isMine;
}
