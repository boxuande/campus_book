package com.bx.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bx.common.BusinessException;
import com.bx.dto.OrderCreateDTO;
import com.bx.entity.Book;
import com.bx.entity.Orders;
import com.bx.enums.OrderStatus;
import com.bx.mapper.BookMapper;
import com.bx.mapper.OrdersMapper;
import com.bx.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 订单服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final BookMapper bookMapper;
    private final OrdersMapper ordersMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> create(OrderCreateDTO dto, Long buyerId) {
        // 1. 查商品
        Book book = bookMapper.selectById(dto.getBookId());
        if (book == null) {
            throw new BusinessException("商品不存在");
        }
        // 2. 仅在售商品可购买
        if (book.getStatus() == null || book.getStatus() != 1) {
            throw new BusinessException("该商品当前不可购买");
        }
        // 3. 不能购买自己的商品
        if (book.getSellerId().equals(buyerId)) {
            throw new BusinessException("不能购买自己发布的商品");
        }

        // 4. 乐观锁扣减商品（条件 UPDATE，pa 先查后改）：成功才继续
        int affected = bookMapper.markSoldWithLock(book.getId(), book.getVersion());
        if (affected == 0) {
            throw new BusinessException(409, "手慢了，这本书已被抢走");
        }

        // 5. 生成订单号（重复则重试一次）+ 取货码，插入订单
        Orders order = new Orders();
        order.setBookId(book.getId());
        order.setBuyerId(buyerId);
        order.setSellerId(book.getSellerId());
        order.setAmount(book.getPrice());
        order.setStatus(OrderStatus.UNPAID.getCode());
        order.setPickupCode(genPickupCode());
        order.setRemark(dto.getRemark());
        order.setVersion(0);
        for (int attempt = 0; attempt < 2; attempt++) {
            order.setOrderNo(genOrderNo(buyerId));
            try {
                ordersMapper.insert(order);
                // 返回 orderId + orderNo
                return Map.of("orderId", order.getId(), "orderNo", order.getOrderNo());
            } catch (DuplicateKeyException e) {
                log.warn("订单号冲突，重试: orderNo={}", order.getOrderNo());
            }
        }
        // 两次都撞唯一索引，极少见，回滚整个事务
        throw new BusinessException(500, "下单失败，请重试");
    }

    /** 订单号：yyyyMMddHHmmss(14) + 买家id补零后4位 + 4位随机 = 22 位 */
    private String genOrderNo(Long buyerId) {
        return LocalDateTime.now().format(TS)
                + String.format("%04d", buyerId % 10000)
                + String.format("%04d", RANDOM.nextInt(10000));
    }

    /** 6 位数字取货码 */
    private String genPickupCode() {
        return String.format("%06d", RANDOM.nextInt(1000000));
    }

    @Override
    public void pay(Long orderId, Long userId) {
        Orders order = changeStatus(orderId, userId, OrderStatus.TO_PICKUP);
        saveStatus(order.getId(), OrderStatus.TO_PICKUP, null);
    }

    @Override
    public void finish(Long orderId, Long userId) {
        Orders order = changeStatus(orderId, userId, OrderStatus.FINISHED);
        saveStatus(order.getId(), OrderStatus.FINISHED, LocalDateTime.now());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long orderId, Long userId) {
        Orders order = changeStatus(orderId, userId, OrderStatus.CANCELLED);
        saveStatus(order.getId(), OrderStatus.CANCELLED, null);
        // 释放商品回在售（带 status=2 条件，非已购状态不误改）
        int released = bookMapper.releaseToSelling(order.getBookId());
        if (released == 0) {
            log.warn("取消订单释放商品失败(商品可能非已售状态): bookId={}, orderId={}",
                    order.getBookId(), orderId);
        }
    }

    /**
     * 统一状态变更校验：查订单 + 权限 + 状态机，返回 order 供上层复用
     */
    private Orders changeStatus(Long orderId, Long currentUserId, OrderStatus target) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        // 权限：pay/finish 仅买家；cancel 买卖双方
        boolean isBuyer = order.getBuyerId().equals(currentUserId);
        boolean isSeller = order.getSellerId().equals(currentUserId);
        if (target == OrderStatus.CANCELLED) {
            if (!isBuyer && !isSeller) {
                throw new BusinessException(403, "无权操作该订单");
            }
        } else if (!isBuyer) {
            throw new BusinessException(403, "无权操作该订单");
        }

        // 状态机校验（跳状态在此被拦截）
        OrderStatus from = OrderStatus.of(order.getStatus());
        OrderStatus.checkTransfer(from, target);
        return order;
    }

    /** 落库状态变更（finishTime 可空，仅 finish 场景有值） */
    private void saveStatus(Long orderId, OrderStatus target, LocalDateTime finishTime) {
        Orders change = new Orders();
        change.setId(orderId);
        change.setStatus(target.getCode());
        change.setFinishTime(finishTime);
        ordersMapper.updateById(change);
    }
}
