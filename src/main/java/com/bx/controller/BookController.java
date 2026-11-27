package com.bx.controller;

import com.bx.common.Result;
import com.bx.util.UserContext;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 图书接口（模块未实现，先建验收用占位）
 */
@RestController
@RequestMapping("/api/book")
public class BookController {

    /** 发布图书（占位接口，用于验证拦截器注入 userId） */
    @PostMapping("/publish")
    public Result<String> publish() {
        return Result.ok("userId=" + UserContext.getUserId());
    }
}
