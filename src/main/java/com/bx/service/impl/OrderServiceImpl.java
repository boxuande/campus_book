package com.bx.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.bx.common.BusinessException;
import com.bx.dto.OrderCreateDTO;
import com.bx.entity.Book;
import com.bx.entity.Orders;
import com.bx.entity.User;
import com.bx.enums.OrderStatus;
import com.bx.mapper.BookMapper;
import com.bx.mapper.OrdersMapper;
import com.bx.mapper.UserMapper;
import com.bx.service.OrderService;
import com.bx.vo.OrderDetailVO;
import com.bx.vo.OrderVO;
import com.bx.vo.PageResult;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 订单服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final SecureRandom RANDOM = new SecureRandom();

    /** 未付款订单超时阈值：超过即被定时任务自动取消 */
    private static final Duration UNPAID_EXPIRE = Duration.ofMinutes(30);

    private final BookMapper bookMapper;
    private final OrdersMapper ordersMapper;
    private final UserMapper userMapper;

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

        // 4. 乐观锁扣减商品（条件 UPDATE + 版本号/状态双校验，不是先查后改；先查仅为取校验参数）：成功才继续
        int affected = bookMapper.markSoldWithLock(book.getId(), book.getVersion());
        if (affected == 0) {
            throw new BusinessException(409, "手慢了，这本书已被抢走");
        }

        // 5. 生成订单号（重复则重试一次）+ 取货码，插入订单
        Orders order = new Orders();
        order.setBookId(book.getId());
        // 快照：书名/封面随订单固化，商品后续删除/编辑不影响历史订单展示
        order.setBookTitle(book.getTitle());
        order.setBookCoverImg(book.getCoverImg());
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
        saveStatus(order.getId(), order.getStatus(), OrderStatus.TO_PICKUP, null);
    }

    @Override
    public void finish(Long orderId, Long userId) {
        Orders order = changeStatus(orderId, userId, OrderStatus.FINISHED);
        saveStatus(order.getId(), order.getStatus(), OrderStatus.FINISHED, LocalDateTime.now());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long orderId, Long userId) {
        Orders order = changeStatus(orderId, userId, OrderStatus.CANCELLED);
        saveStatus(order.getId(), order.getStatus(), OrderStatus.CANCELLED, null);
        // 释放商品回在售（带 status=2 条件，非已购状态不误改）
        int released = bookMapper.releaseToSelling(order.getBookId());
        if (released == 0) {
            log.warn("取消订单释放商品失败(商品可能非已售状态): bookId={}, orderId={}",
                    order.getBookId(), orderId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminCancel(Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        // 状态机校验：仅待付款/待自提可强制取消
        OrderStatus from = OrderStatus.of(order.getStatus());
        if (from != OrderStatus.UNPAID && from != OrderStatus.TO_PICKUP) {
            throw new BusinessException(400,
                    "订单当前为【" + from.getDesc() + "】，不能变更为【已取消】");
        }
        saveStatus(order.getId(), order.getStatus(), OrderStatus.CANCELLED, null);
        // 释放商品回在售（带 status=2 条件，非已购状态不误改）
        int released = bookMapper.releaseToSelling(order.getBookId());
        if (released == 0) {
            log.warn("管理员取消释放商品失败(商品可能非已售状态): bookId={}, orderId={}",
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

    /**
     * 落库状态变更（finishTime 可空，仅 finish 场景有值）。
     * WHERE 带旧状态：changeStatus 的内存校验与落库之间有并发窗口，
     * 后到者 affected=0 直接拒绝，状态机校验才算真正原子
     */
    private void saveStatus(Long orderId, int fromStatus, OrderStatus target, LocalDateTime finishTime) {
        Orders change = new Orders();
        change.setStatus(target.getCode());
        change.setFinishTime(finishTime);
        int affected = ordersMapper.update(change, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .eq(Orders::getStatus, fromStatus));
        if (affected == 0) {
            throw new BusinessException(409, "订单状态已变化，请刷新后重试");
        }
    }

    @Override
    public OrderDetailVO detail(Long orderId, Long userId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        // 买卖双方可看，第三人 403
        boolean isBuyer = order.getBuyerId().equals(userId);
        boolean isSeller = order.getSellerId().equals(userId);
        if (!isBuyer && !isSeller) {
            throw new BusinessException(403, "无权操作该订单");
        }

        // 商品 + 买卖双方用户：各一次查询，无 N+1
        Book book = bookMapper.selectById(order.getBookId());
        List<User> users = userMapper.selectBatchIds(
                order.getBuyerId().equals(order.getSellerId())
                        ? List.of(order.getBuyerId())
                        : List.of(order.getBuyerId(), order.getSellerId()));
        User buyer = null;
        User seller = null;
        for (User user : users) {
            if (user.getId().equals(order.getBuyerId())) {
                buyer = user;
            }
            if (user.getId().equals(order.getSellerId())) {
                seller = user;
            }
        }

        OrderDetailVO vo = new OrderDetailVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setBookId(order.getBookId());
        vo.setAmount(order.getAmount());
        OrderStatus status = OrderStatus.of(order.getStatus());
        vo.setStatus(status.getCode());
        vo.setStatusText(status.getDesc());
        vo.setPickupCode(order.getPickupCode());
        vo.setRemark(order.getRemark());
        vo.setCreateTime(order.getCreateTime());
        vo.setFinishTime(order.getFinishTime());
        // 书名/封面优先用下单快照，旧数据（无快照）回退联 book 表
        if (order.getBookTitle() != null || order.getBookCoverImg() != null) {
            vo.setBookTitle(order.getBookTitle());
            vo.setBookCoverImg(order.getBookCoverImg());
        } else if (book != null) {
            vo.setBookTitle(book.getTitle());
            vo.setBookCoverImg(book.getCoverImg());
        }
        if (buyer != null) {
            vo.setBuyerId(buyer.getId());
            vo.setBuyerNickname(buyer.getNickname());
            vo.setBuyerPhone(buyer.getPhone());
        }
        if (seller != null) {
            vo.setSellerId(seller.getId());
            vo.setSellerNickname(seller.getNickname());
            vo.setSellerPhone(seller.getPhone());
        }
        return vo;
    }

    @Override
    public PageResult<OrderVO> myOrders(Long userId, boolean buyer, Integer pageNum, Integer pageSize,
                                        Integer status) {
        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 12 : pageSize;
        size = Math.min(size, 50);

        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<Orders>()
                .eq(buyer, Orders::getBuyerId, userId)
                .eq(!buyer, Orders::getSellerId, userId)
                .eq(status != null, Orders::getStatus, status)
                .orderByDesc(Orders::getCreateTime);
        Page<Orders> result = ordersMapper.selectPage(new Page<>(page, size), wrapper);
        List<Orders> records = result.getRecords();

        // 批量填充：本页 bookIds 一次 IN、对方 userIds 一次 IN，Map 回填
        Map<Long, Book> bookMap = Collections.emptyMap();
        Map<Long, User> userMap = Collections.emptyMap();
        if (!records.isEmpty()) {
            Set<Long> bookIds = records.stream().map(Orders::getBookId).collect(Collectors.toSet());
            bookMap = bookMapper.selectBatchIds(bookIds).stream()
                    .collect(Collectors.toMap(Book::getId, b -> b));
            Set<Long> userIds = records.stream()
                    .map(o -> buyer ? o.getSellerId() : o.getBuyerId())
                    .collect(Collectors.toSet());
            userMap = userMapper.selectBatchIds(userIds).stream()
                    .collect(Collectors.toMap(User::getId, u -> u));
        }
        Map<Long, Book> finalBookMap = bookMap;
        Map<Long, User> finalUserMap = userMap;

        List<OrderVO> voList = records.stream().map(order -> toVO(order, buyer, finalBookMap, finalUserMap))
                .collect(Collectors.toList());
        return new PageResult<>(voList, result.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int autoCancelExpiredOrders() {
        List<Orders> expired = ordersMapper.selectList(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getStatus, OrderStatus.UNPAID.getCode())
                .lt(Orders::getCreateTime, LocalDateTime.now().minus(UNPAID_EXPIRE)));
        int cancelled = 0;
        for (Orders order : expired) {
            // 条件 UPDATE 占住状态位：用户恰好在扫描间隙手动取消时 affected=0，跳过
            Orders change = new Orders();
            change.setStatus(OrderStatus.CANCELLED.getCode());
            int affected = ordersMapper.update(change, new LambdaUpdateWrapper<Orders>()
                    .eq(Orders::getId, order.getId())
                    .eq(Orders::getStatus, OrderStatus.UNPAID.getCode()));
            if (affected == 0) {
                continue;
            }
            int released = bookMapper.releaseToSelling(order.getBookId());
            if (released == 0) {
                log.warn("自动取消释放商品失败(商品可能非已售状态): orderId={}, bookId={}",
                        order.getId(), order.getBookId());
            }
            cancelled++;
        }
        return cancelled;
    }

    private OrderVO toVO(Orders order, boolean buyer, Map<Long, Book> bookMap, Map<Long, User> userMap) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setBookId(order.getBookId());
        vo.setAmount(order.getAmount());
        OrderStatus status = OrderStatus.of(order.getStatus());
        vo.setStatus(status.getCode());
        vo.setStatusText(status.getDesc());
        vo.setPickupCode(order.getPickupCode());
        vo.setCreateTime(order.getCreateTime());

        Book book = bookMap.get(order.getBookId());
        // 书名/封面优先用下单快照，旧数据（无快照）回退联 book 表
        if (order.getBookTitle() != null || order.getBookCoverImg() != null) {
            vo.setBookTitle(order.getBookTitle());
            vo.setBookCoverImg(order.getBookCoverImg());
        } else if (book != null) {
            vo.setBookTitle(book.getTitle());
            vo.setBookCoverImg(book.getCoverImg());
        }
        // 对方：我的订单买方视角=卖家，卖方视角=买家
        User counterparty = userMap.get(buyer ? order.getSellerId() : order.getBuyerId());
        if (counterparty != null) {
            vo.setCounterpartyNickname(counterparty.getNickname());
        }
        return vo;
    }
}
