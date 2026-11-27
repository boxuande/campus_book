package com.bx.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bx.common.BusinessException;
import com.bx.dto.MessageSendDTO;
import com.bx.entity.Book;
import com.bx.entity.Message;
import com.bx.entity.User;
import com.bx.mapper.BookMapper;
import com.bx.mapper.MessageMapper;
import com.bx.mapper.UserMapper;
import com.bx.service.MessageService;
import com.bx.vo.ConversationVO;
import com.bx.vo.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 私信服务实现
 */
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessageMapper messageMapper;
    private final UserMapper userMapper;
    private final BookMapper bookMapper;

    @Override
    public Long send(MessageSendDTO dto, Long fromUserId) {
        // 不能给自己发消息
        if (dto.getToUserId().equals(fromUserId)) {
            throw new BusinessException("不能给自己发消息");
        }
        // 收件人必须存在
        User toUser = userMapper.selectById(dto.getToUserId());
        if (toUser == null) {
            throw new BusinessException("用户不存在");
        }
        // 关联图书必须存在（可空）
        if (dto.getBookId() != null) {
            Book book = bookMapper.selectById(dto.getBookId());
            if (book == null) {
                throw new BusinessException("商品不存在");
            }
        }

        Message message = new Message();
        message.setFromUserId(fromUserId);
        message.setToUserId(dto.getToUserId());
        message.setBookId(dto.getBookId());
        message.setContent(dto.getContent());
        message.setIsRead(0);
        messageMapper.insert(message);
        return message.getId();
    }

    @Override
    public PageResult<ConversationVO> conversations(Long userId, Integer pageNum, Integer pageSize) {
        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 20 : pageSize;
        size = Math.min(size, 50);

        // 一条聚合 SQL 成型：归一化分组取最新消息 + 批量未读数 + 对方信息，无 N+1
        Page<ConversationVO> result = messageMapper.selectConversations(new Page<>(page, size), userId);
        return new PageResult<>(result.getRecords(), result.getTotal(), page, size);
    }
}
