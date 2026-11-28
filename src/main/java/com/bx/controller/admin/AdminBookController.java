package com.bx.controller.admin;

import com.bx.common.Result;
import com.bx.service.AdminService;
import com.bx.vo.AdminBookVO;
import com.bx.vo.PageResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端图书接口（违规下架/恢复/删除）
 */
@RestController
@RequestMapping("/api/admin/book")
public class AdminBookController {

    private final AdminService adminService;

    public AdminBookController(AdminService adminService) {
        this.adminService = adminService;
    }

    /** 全量图书列表：keyword 模糊书名，status/category 筛选 */
    @GetMapping("/list")
    public Result<PageResult<AdminBookVO>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return Result.ok(adminService.bookList(keyword, status, category, pageNum, pageSize));
    }

    /** 下架图书（违规内容处理） */
    @PutMapping("/offline/{id}")
    public Result<Void> offline(@PathVariable Long id) {
        adminService.offlineBook(id);
        return Result.ok();
    }

    /** 恢复上架 */
    @PutMapping("/online/{id}")
    public Result<Void> online(@PathVariable Long id) {
        adminService.onlineBook(id);
        return Result.ok();
    }

    /** 删除图书（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminService.deleteBook(id);
        return Result.ok();
    }
}
