package com.bx.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import com.bx.vo.MessageVO;
import com.bx.vo.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 私信服务实现
 */
@Slf4j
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

    @Override
    public PageResult<MessageVO> chat(Long userId, Long otherUserId, Integer pageNum, Integer pageSize) {
        // 对方必须存在
        User other = userMapper.selectById(otherUserId);
        if (other == null) {
            throw new BusinessException("用户不存在");
        }

        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 20 : pageSize;
        size = Math.min(size, 50);

        // 先按 id 倒序取最新一页，再在 Java 里反转成页内正序
        Page<Message> result = messageMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getFromUserId, userId).eq(Message::getToUserId, otherUserId)
                        .or(wrapper2 -> wrapper2.eq(Message::getFromUserId, otherUserId)
                                .eq(Message::getToUserId, userId))
                        .orderByDesc(Message::getId));
        List<Message> records = new ArrayList<>(result.getRecords());
        Collections.reverse(records);

        // 批量填充关联图书信息（商品小卡片展示用），一次 IN 无 N+1
        List<Long> bookIds = records.stream()
                .map(Message::getBookId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, Book> bookMap = bookIds.isEmpty()
                ? Collections.emptyMap()
                : bookMapper.selectBatchIds(bookIds).stream()
                        .collect(Collectors.toMap(Book::getId, b -> b));

        List<MessageVO> voList = records.stream()
                .map(m -> {
                    MessageVO vo = toVO(m, userId);
                    if (m.getBookId() != null) {
                        Book book = bookMap.get(m.getBookId());
                        if (book != null) {
                            vo.setBookTitle(book.getTitle());
                            vo.setBookCoverImg(book.getCoverImg());
                        }
                    }
                    return vo;
                })
                .collect(Collectors.toList());

        // 标记已读：只更新未读，失败不影响消息返回
        try {
            messageMapper.markRead(userId, otherUserId);
        } catch (Exception e) {
            log.warn("标记已读失败, userId={}, otherUserId={}", userId, otherUserId, e);
        }
        return new PageResult<>(voList, result.getTotal(), page, size);
    }

    private MessageVO toVO(Message message, Long currentUserId) {
        MessageVO vo = new MessageVO();
        vo.setId(message.getId());
        vo.setContent(message.getContent());
        vo.setBookId(message.getBookId());
        vo.setIsRead(message.getIsRead());
        vo.setCreateTime(message.getCreateTime());
        vo.setFromUserId(message.getFromUserId());
        vo.setToUserId(message.getToUserId());
        vo.setIsMine(message.getFromUserId().equals(currentUserId));
        return vo;
    }

    @Override
    public long unreadCount(Long userId) {
        // 轻量 COUNT，无 JOIN；无未读时 COUNT(*) 天然返回 0
        return messageMapper.countUnread(userId);
    }
}
