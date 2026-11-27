package com.bx.controller;

import com.bx.common.BusinessException;
import com.bx.common.Result;
import com.bx.dto.MessageSendDTO;
import com.bx.service.MessageService;
import com.bx.util.UserContext;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
}
