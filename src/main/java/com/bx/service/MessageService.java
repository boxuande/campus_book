package com.bx.service;

import com.bx.dto.MessageSendDTO;

/**
 * 私信服务
 */
public interface MessageService {

    /** 发送私信，返回新建消息 id */
    Long send(MessageSendDTO dto, Long fromUserId);
}
