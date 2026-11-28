package com.bx.controller.admin;

import com.bx.common.Result;
import com.bx.service.AdminService;
import com.bx.vo.AdminUserVO;
import com.bx.vo.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端用户接口（封禁/解封）
 */
@RestController
@RequestMapping("/api/admin/user")
public class AdminUserController {

    private final AdminService adminService;

    public AdminUserController(AdminService adminService) {
        this.adminService = adminService;
    }

    /** 用户列表：keyword 模糊匹配用户名/昵称，status 筛选账号状态 */
    @GetMapping("/list")
    public Result<PageResult<AdminUserVO>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return Result.ok(adminService.userList(keyword, status, pageNum, pageSize));
    }

    /** 封禁用户：即时生效（已签发 token 的请求也会被登录拦截器拒绝） */
    @PutMapping("/ban/{id}")
    public Result<Void> ban(@PathVariable Long id) {
        adminService.banUser(id);
        return Result.ok();
    }

    /** 解封用户 */
    @PutMapping("/unban/{id}")
    public Result<Void> unban(@PathVariable Long id) {
        adminService.unbanUser(id);
        return Result.ok();
    }
}
