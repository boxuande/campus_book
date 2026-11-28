package com.bx.controller;

import com.bx.common.BusinessException;
import com.bx.common.Result;
import com.bx.dto.BookPublishDTO;
import com.bx.dto.BookQueryDTO;
import com.bx.dto.BookUpdateDTO;
import com.bx.service.BookService;
import com.bx.util.JwtUtil;
import com.bx.util.UserContext;
import com.bx.vo.BookDetailVO;
import com.bx.vo.BookVO;
import com.bx.vo.MyBookVO;
import com.bx.vo.PageResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 图书接口
 */
@Validated
@RestController
@RequestMapping("/api/book")
public class BookController {

    private final BookService bookService;
    private final JwtUtil jwtUtil;

    public BookController(BookService bookService, JwtUtil jwtUtil) {
        this.bookService = bookService;
        this.jwtUtil = jwtUtil;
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

    /** 图书列表（公开接口，无需登录） */
    @GetMapping("/list")
    public Result<PageResult<BookVO>> list(BookQueryDTO query) {
        return Result.ok(bookService.list(query));
    }

    /** 图书详情（公开接口；带有效 token 则能看到卖家电话） */
    @GetMapping("/detail/{id}")
    public Result<BookDetailVO> detail(@PathVariable Long id,
                                       @RequestHeader(value = "Authorization", required = false) String authorization) {
        // /api/book/detail/** 在拦截器放行名单里，这里的 token 为"可选解析"：
        // 带了有效 token 就解析出 userId，无效/缺失都当作未登录，不拦截
        Long loginUserId = UserContext.getUserId();
        if (loginUserId == null && authorization != null && !authorization.isBlank()) {
            String token = authorization.startsWith("Bearer ")
                    ? authorization.substring(7) : authorization;
            try {
                loginUserId = jwtUtil.parseToken(token);
            } catch (Exception e) {
                // 无效 token 按未登录处理
            }
        }
        return Result.ok(bookService.detail(id, loginUserId));
    }

    /** 编辑商品（部分更新） */
    @PutMapping("/update/{id}")
    public Result<Void> update(@PathVariable Long id, @Validated @RequestBody BookUpdateDTO dto) {
        bookService.updateBook(id, requireLogin(), dto);
        return Result.ok();
    }

    /** 下架商品 */
    @PutMapping("/offline/{id}")
    public Result<Void> offline(@PathVariable Long id) {
        bookService.offline(id, requireLogin());
        return Result.ok();
    }

    /** 重新上架 */
    @PutMapping("/online/{id}")
    public Result<Void> online(@PathVariable Long id) {
        bookService.online(id, requireLogin());
        return Result.ok();
    }

    /** 标记已售出 */
    @PutMapping("/sold/{id}")
    public Result<Void> sold(@PathVariable Long id) {
        bookService.markSold(id, requireLogin());
        return Result.ok();
    }

    /** 删除商品（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        bookService.delete(id, requireLogin());
        return Result.ok();
    }

    /** 我发布的图书列表（必须登录） */
    @GetMapping("/my")
    public Result<PageResult<MyBookVO>> my(@RequestParam(required = false) Integer pageNum,
                                           @RequestParam(required = false) Integer pageSize,
                                           @RequestParam(required = false) Integer status) {
        return Result.ok(bookService.myBooks(requireLogin(), pageNum, pageSize, status));
    }

    private Long requireLogin() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        return userId;
    }
}
