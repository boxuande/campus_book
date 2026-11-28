package com.bx.controller.admin;

import com.bx.common.Result;
import com.bx.service.AdminService;
import com.bx.service.OrderService;
import com.bx.vo.AdminOrderVO;
import com.bx.vo.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端订单接口（纠纷干预）
 */
@RestController
@RequestMapping("/api/admin/order")
public class AdminOrderController {

    private final AdminService adminService;
    private final OrderService orderService;

    public AdminOrderController(AdminService adminService, OrderService orderService) {
        this.adminService = adminService;
        this.orderService = orderService;
    }

    /** 全量订单列表：status 筛选 + orderNo 前缀查询 */
    @GetMapping("/list")
    public Result<PageResult<AdminOrderVO>> list(
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return Result.ok(adminService.orderList(status, orderNo, pageNum, pageSize));
    }

    /** 强制取消订单（仅待付款/待自提可取消，取消后商品回在售） */
    @PutMapping("/cancel/{id}")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.adminCancel(id);
        return Result.ok();
    }
}
