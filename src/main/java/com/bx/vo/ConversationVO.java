package com.bx.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话列表项返回体
 */
@Data
public class ConversationVO {

    /** 对方用户id */
    private Long peerId;

    private String peerNickname;

    private String peerAvatar;

    /** 最近一条消息内容 */
    private String lastContent;

    /** 最近一条消息时间 */
    private LocalDateTime lastCreateTime;

    /** 最近一条消息id */
    private Long lastMsgId;

    /** 对方发给我且未读的消息数 */
    private Integer unreadCount;
}
