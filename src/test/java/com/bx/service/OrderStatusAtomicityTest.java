package com.bx.service;

import com.bx.common.BusinessException;
import com.bx.dto.OrderCreateDTO;
import com.bx.entity.Book;
import com.bx.entity.Orders;
import com.bx.entity.User;
import com.bx.enums.OrderStatus;
import com.bx.mapper.BookMapper;
import com.bx.mapper.OrdersMapper;
import com.bx.mapper.UserMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 订单状态变更原子性集成测试（真实 MySQL）。
 * saveStatus 用 WHERE id=? AND status=旧状态 的条件 UPDATE，
 * 并发下恰好一方成功，状态机不再有"先查后改"窗口。
 */
@SpringBootTest
class OrderStatusAtomicityTest {

    @Autowired
    private OrderService orderService;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private BookMapper bookMapper;
    @Autowired
    private OrdersMapper ordersMapper;

    private User buyer;
    private User seller;
    private Book book;
    private Long orderId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        buyer = insertUser("tbuy" + suffix);
        seller = insertUser("tsel" + suffix);
        book = insertBook(seller.getId());
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setBookId(book.getId());
        java.util.Map<String, Object> created = orderService.create(dto, buyer.getId());
        orderId = ((Number) created.get("orderId")).longValue();
    }

    @AfterEach
    void cleanUp() {
        if (orderId != null) {
            ordersMapper.deleteById(orderId);
        }
        if (book != null && book.getId() != null) {
            bookMapper.deleteById(book.getId());
        }
        if (buyer != null && buyer.getId() != null) {
            userMapper.deleteById(buyer.getId());
        }
        if (seller != null && seller.getId() != null) {
            userMapper.deleteById(seller.getId());
        }
    }

    /** 已支付后再支付：顺序重放先撞状态机（400）；409 是并发窗口才走的条件 UPDATE 路径 */
    @Test
    void secondPayAfterPaid_isRejected() {
        orderService.pay(orderId, buyer.getId());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderService.pay(orderId, buyer.getId()));
        assertEquals(400, ex.getCode());
        assertEquals(OrderStatus.TO_PICKUP.getCode(), ordersMapper.selectById(orderId).getStatus());
    }

    /** 多线程同时支付：恰好一笔成功，终态一致 */
    @Test
    void concurrentDoublePay_exactlyOneWins() throws Exception {
        List<Callable<Void>> pays = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            pays.add(() -> {
                orderService.pay(orderId, buyer.getId());
                return null;
            });
        }

        assertEquals(1, runRace(pays));
        assertEquals(OrderStatus.TO_PICKUP.getCode(), ordersMapper.selectById(orderId).getStatus());
    }

    /** 买家支付与卖家取消并发：恰好一方成功，且商品状态与胜出方一致 */
    @Test
    void concurrentPayAndCancel_exactlyOneWins() throws Exception {
        int wins = runRace(List.of(
                () -> {
                    orderService.pay(orderId, buyer.getId());
                    return null;
                },
                () -> {
                    orderService.cancel(orderId, seller.getId());
                    return null;
                }));

        assertEquals(1, wins);
        Orders after = ordersMapper.selectById(orderId);
        Book bookAfter = bookMapper.selectById(book.getId());
        if (after.getStatus().equals(OrderStatus.TO_PICKUP.getCode())) {
            // 支付胜出：商品保持已售
            assertEquals(2, bookAfter.getStatus());
        } else {
            // 取消胜出：商品释放回在售
            assertEquals(OrderStatus.CANCELLED.getCode(), after.getStatus());
            assertEquals(1, bookAfter.getStatus());
        }
    }

    /** 已完成订单不可再取消（状态机校验在并发修复后依旧生效） */
    @Test
    void finishedOrder_cannotBeCancelled() {
        orderService.pay(orderId, buyer.getId());
        orderService.finish(orderId, buyer.getId());

        assertThrows(BusinessException.class, () -> orderService.cancel(orderId, buyer.getId()));
        assertThrows(BusinessException.class, () -> orderService.cancel(orderId, seller.getId()));
        assertEquals(OrderStatus.FINISHED.getCode(), ordersMapper.selectById(orderId).getStatus());
    }

    /** 取消订单释放商品回在售 */
    @Test
    void cancel_releasesBookToSelling() {
        orderService.cancel(orderId, buyer.getId());
        assertEquals(OrderStatus.CANCELLED.getCode(), ordersMapper.selectById(orderId).getStatus());
        assertEquals(1, bookMapper.selectById(book.getId()).getStatus());
    }

    /** 并发执行所有操作，返回成功（未抛 BusinessException）的个数 */
    private int runRace(List<Callable<Void>> ops) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(ops.size());
        try {
            CyclicBarrier barrier = new CyclicBarrier(ops.size());
            List<Future<Boolean>> futures = new ArrayList<>();
            for (Callable<Void> op : ops) {
                futures.add(pool.submit(() -> {
                    barrier.await(5, TimeUnit.SECONDS);
                    try {
                        op.call();
                        return true;
                    } catch (BusinessException e) {
                        return false;
                    }
                }));
            }
            int wins = 0;
            for (Future<Boolean> f : futures) {
                if (f.get(10, TimeUnit.SECONDS)) {
                    wins++;
                }
            }
            return wins;
        } finally {
            pool.shutdownNow();
        }
    }

    private User insertUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setPassword("test");
        user.setNickname(username);
        userMapper.insert(user);
        return user;
    }

    private Book insertBook(Long sellerId) {
        Book book = new Book();
        book.setTitle("原子性测试教材");
        book.setPrice(new BigDecimal("33.50"));
        book.setCategory("教材");
        book.setSellerId(sellerId);
        book.setStatus(1);
        book.setViewCount(0);
        book.setVersion(0);
        book.setDeleted(0);
        bookMapper.insert(book);
        return book;
    }
}
