package com.bx.service;

import com.bx.dto.OrderCreateDTO;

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
}
