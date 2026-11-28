package com.bx.controller.admin;

import com.bx.common.Result;
import com.bx.service.AdminService;
import com.bx.vo.AdminStatsVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端数据概览接口（/api/admin/** 由管理员拦截器统一校验角色）
 */
@RestController
@RequestMapping("/api/admin")
public class AdminStatsController {

    private final AdminService adminService;

    public AdminStatsController(AdminService adminService) {
        this.adminService = adminService;
    }

    /** 数据概览：用户/图书/订单计数、成交总额、近 7 天趋势 */
    @GetMapping("/stats")
    public Result<AdminStatsVO> stats() {
        return Result.ok(adminService.stats());
    }
}
