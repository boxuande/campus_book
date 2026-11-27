package com.bx.service;

import com.bx.dto.MessageSendDTO;
import com.bx.vo.ConversationVO;
import com.bx.vo.MessageVO;
import com.bx.vo.PageResult;

/**
 * 私信服务
 */
public interface MessageService {

    /** 发送私信，返回新建消息 id */
    Long send(MessageSendDTO dto, Long fromUserId);

    /** 当前用户会话列表（按最近一条消息倒序，聚合 SQL 一次成型） */
    PageResult<ConversationVO> conversations(Long userId, Integer pageNum, Integer pageSize);

    /** 与指定用户的聊天记录（每页最新且页内按 id 正序），查后自动标记已读 */
    PageResult<MessageVO> chat(Long userId, Long otherUserId, Integer pageNum, Integer pageSize);

    /** 我的未读消息总数（前端轮询） */
    long unreadCount(Long userId);
}
