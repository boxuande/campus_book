package com.bx.service;

import com.bx.dto.OrderCreateDTO;
import com.bx.vo.OrderDetailVO;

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

    /** 订单详情（买卖双方均可查看） */
    OrderDetailVO detail(Long orderId, Long userId);
}
