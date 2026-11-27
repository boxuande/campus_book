package com.bx.controller;

import com.bx.common.BusinessException;
import com.bx.common.Result;
import com.bx.dto.BookPublishDTO;
import com.bx.service.BookService;
import com.bx.util.UserContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 图书接口
 */
@Validated
@RestController
@RequestMapping("/api/book")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    /** 发布图书 */
    @PostMapping("/publish")
    public Result<Long> publish(@Validated @RequestBody BookPublishDTO dto) {
        Long sellerId = UserContext.getUserId();
        if (sellerId == null) {
            throw new BusinessException(401, "请先登录");
        }
        return Result.ok(bookService.publish(dto, sellerId));
    }
}
