package com.bx.service;

import com.bx.dto.OrderCreateDTO;
import com.bx.entity.Book;
import com.bx.entity.Orders;
import com.bx.entity.User;
import com.bx.enums.OrderStatus;
import com.bx.mapper.BookMapper;
import com.bx.mapper.OrdersMapper;
import com.bx.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 订单超时自动取消集成测试：UNPAID 超 30 分钟 → 自动 CANCELLED + 商品释放；未超时的不动
 */
@SpringBootTest
class OrderAutoCancelTest {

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
    private Book expiredBook;
    private Book freshBook;
    private Long expiredOrderId;
    private Long freshOrderId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        buyer = insertUser("tautb" + suffix);
        seller = insertUser("tauts" + suffix);
        expiredBook = insertBook();
        freshBook = insertBook();

        expiredOrderId = createOrder(expiredBook.getId());
        freshOrderId = createOrder(freshBook.getId());
        // 把第一笔订单的下单时间拨回 31 分钟前，越过 30 分钟阈值
        ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, expiredOrderId)
                .set(Orders::getCreateTime, LocalDateTime.now().minusMinutes(31)));
    }

    @AfterEach
    void cleanUp() {
        if (expiredOrderId != null) {
            ordersMapper.deleteById(expiredOrderId);
        }
        if (freshOrderId != null) {
            ordersMapper.deleteById(freshOrderId);
        }
        if (expiredBook != null) {
            bookMapper.deleteById(expiredBook.getId());
        }
        if (freshBook != null) {
            bookMapper.deleteById(freshBook.getId());
        }
        if (buyer != null) {
            userMapper.deleteById(buyer.getId());
        }
        if (seller != null) {
            userMapper.deleteById(seller.getId());
        }
    }

    @Test
    void expiredUnpaidOrder_autoCancelledAndBookReleased() {
        int cancelled = orderService.autoCancelExpiredOrders();
        assertTrue(cancelled >= 1);

        Orders expired = ordersMapper.selectById(expiredOrderId);
        assertEquals(OrderStatus.CANCELLED.getCode(), expired.getStatus());
        // 商品释放回在售
        assertEquals(1, bookMapper.selectById(expiredBook.getId()).getStatus());

        // 未超时订单不受影响
        Orders fresh = ordersMapper.selectById(freshOrderId);
        assertEquals(OrderStatus.UNPAID.getCode(), fresh.getStatus());
        assertEquals(2, bookMapper.selectById(freshBook.getId()).getStatus());
    }

    @Test
    void autoCancel_isIdempotent() {
        orderService.autoCancelExpiredOrders();
        // 再跑一轮：该单已是终态，不会重复处理
        int second = orderService.autoCancelExpiredOrders();
        assertEquals(0, second);
    }

    private Long createOrder(Long bookId) {
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setBookId(bookId);
        Map<String, Object> created = orderService.create(dto, buyer.getId());
        return ((Number) created.get("orderId")).longValue();
    }

    private User insertUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setPassword("test");
        user.setNickname(username);
        userMapper.insert(user);
        return user;
    }

    private Book insertBook() {
        Book book = new Book();
        book.setTitle("自动取消测试教材");
        book.setPrice(new BigDecimal("12.00"));
        book.setCategory("教材");
        book.setSellerId(seller.getId());
        book.setStatus(1);
        book.setViewCount(0);
        book.setVersion(0);
        book.setDeleted(0);
        bookMapper.insert(book);
        return book;
    }
}
