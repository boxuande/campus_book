package com.bx.controller;

import com.bx.common.BusinessException;
import com.bx.common.Result;
import com.bx.dto.MessageSendDTO;
import com.bx.service.MessageService;
import com.bx.util.UserContext;
import com.bx.vo.ConversationVO;
import com.bx.vo.MessageVO;
import com.bx.vo.PageResult;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 私信接口
 */
@Validated
@RestController
@RequestMapping("/api/message")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    /** 发送私信（需登录） */
    @PostMapping("/send")
    public Result<Long> send(@Valid @RequestBody MessageSendDTO dto) {
        Long fromUserId = UserContext.getUserId();
        if (fromUserId == null) {
            throw new BusinessException(401, "请先登录");
        }
        return Result.ok(messageService.send(dto, fromUserId));
    }

    /** 会话列表（需登录） */
    @GetMapping("/conversations")
    public Result<PageResult<ConversationVO>> conversations(@RequestParam(required = false) Integer pageNum,
                                                            @RequestParam(required = false) Integer pageSize) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        return Result.ok(messageService.conversations(userId, pageNum, pageSize));
    }

    /** 与指定用户的聊天记录（需登录，自动标记已读） */
    @GetMapping("/chat/{otherUserId}")
    public Result<PageResult<MessageVO>> chat(@PathVariable Long otherUserId,
                                              @RequestParam(required = false) Integer pageNum,
                                              @RequestParam(required = false) Integer pageSize) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        return Result.ok(messageService.chat(userId, otherUserId, pageNum, pageSize));
    }

    /** 我的未读消息总数（前端轮询，轻量） */
    @GetMapping("/unread-count")
    public Result<Long> unreadCount() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        return Result.ok(messageService.unreadCount(userId));
    }
}
