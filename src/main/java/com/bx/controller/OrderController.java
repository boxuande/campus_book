package com.bx.controller;

import com.bx.common.BusinessException;
import com.bx.common.Result;
import com.bx.dto.OrderCreateDTO;
import com.bx.service.OrderService;
import com.bx.util.UserContext;
import com.bx.vo.OrderDetailVO;
import com.bx.vo.OrderVO;
import com.bx.vo.PageResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 订单接口
 */
@Validated
@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** 下单 */
    @PostMapping("/create")
    public Result<Map<String, Object>> create(@Validated @RequestBody OrderCreateDTO dto) {
        Long buyerId = UserContext.getUserId();
        if (buyerId == null) {
            throw new BusinessException(401, "请先登录");
        }
        return Result.ok(orderService.create(dto, buyerId));
    }

    /** 付款 */
    @PutMapping("/pay/{id}")
    public Result<Void> pay(@PathVariable Long id) {
        orderService.pay(id, requireLogin());
        return Result.ok();
    }

    /** 确认完成 */
    @PutMapping("/finish/{id}")
    public Result<Void> finish(@PathVariable Long id) {
        orderService.finish(id, requireLogin());
        return Result.ok();
    }

    /** 取消 */
    @PutMapping("/cancel/{id}")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancel(id, requireLogin());
        return Result.ok();
    }

    /** 订单详情（买卖双方可看） */
    @GetMapping("/detail/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id, requireLogin()));
    }

    /** 我买到的订单 */
    @GetMapping("/my-buy")
    public Result<PageResult<OrderVO>> myBuy(@RequestParam(required = false) Integer pageNum,
                                             @RequestParam(required = false) Integer pageSize,
                                             @RequestParam(required = false) Integer status) {
        return Result.ok(orderService.myOrders(requireLogin(), true, pageNum, pageSize, status));
    }

    /** 我卖出的订单 */
    @GetMapping("/my-sell")
    public Result<PageResult<OrderVO>> mySell(@RequestParam(required = false) Integer pageNum,
                                              @RequestParam(required = false) Integer pageSize,
                                              @RequestParam(required = false) Integer status) {
        return Result.ok(orderService.myOrders(requireLogin(), false, pageNum, pageSize, status));
    }

    private Long requireLogin() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        return userId;
    }
}
