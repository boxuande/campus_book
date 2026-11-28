package com.bx.service;

import com.bx.dto.OrderCreateDTO;
import com.bx.vo.OrderDetailVO;
import com.bx.vo.OrderVO;
import com.bx.vo.PageResult;

import java.util.Map;

/**
 * 订单服务
 */
public interface OrderService {

    /**
     * 下单（并发核心：乐观锁扣减商品后插订单）
     * 返回 orderId / orderNo
     */
    Map<String, Object> create(OrderCreateDTO dto, Long buyerId);

    /** 买家付款：UNPAID → TO_PICKUP */
    void pay(Long orderId, Long userId);

    /** 买家确认完成：TO_PICKUP → FINISHED，记录 finishTime */
    void finish(Long orderId, Long userId);

    /** 取消订单：UNPAID/TO_PICKUP → CANCELLED，释放商品回在售 */
    void cancel(Long orderId, Long userId);

    /** 管理员强制取消订单：仅待付款/待自提可取消，取消后商品回在售 */
    void adminCancel(Long orderId);

    /** 订单详情（买卖双方均可查看） */
    OrderDetailVO detail(Long orderId, Long userId);

    /** 我的订单列表：buyer=true 查我买到的，否则查我卖出的 */
    PageResult<OrderVO> myOrders(Long userId, boolean buyer, Integer pageNum, Integer pageSize, Integer status);

    /** 自动取消超时未付款订单并释放商品，返回取消数量；供定时任务调用 */
    int autoCancelExpiredOrders();
}
