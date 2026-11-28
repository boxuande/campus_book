package com.bx.controller;

import com.bx.dto.OrderCreateDTO;
import com.bx.entity.Book;
import com.bx.entity.Orders;
import com.bx.entity.User;
import com.bx.mapper.BookMapper;
import com.bx.mapper.OrdersMapper;
import com.bx.mapper.UserMapper;
import com.bx.service.OrderService;
import com.bx.util.JwtUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * 管理端集成测试：角色拦截、封禁语义、图书审核、订单干预、数据概览。
 * 真实 MySQL；fixture 用 UUID 后缀隔离，@AfterEach 清理
 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminTest {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private BookMapper bookMapper;
    @Autowired
    private OrdersMapper ordersMapper;
    @Autowired
    private OrderService orderService;

    private User admin;
    private User normal;
    private Book book;
    private Long orderId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        admin = insertUser("tadm" + suffix, 1);
        normal = insertUser("tnor" + suffix, 0);
        book = insertBook(normal.getId());
    }

    @AfterEach
    void cleanUp() {
        if (orderId != null) {
            ordersMapper.deleteById(orderId);
        }
        if (book != null) {
            bookMapper.deleteById(book.getId());
        }
        if (admin != null) {
            userMapper.deleteById(admin.getId());
        }
        if (normal != null) {
            userMapper.deleteById(normal.getId());
        }
    }

    @Test
    void adminApi_rejectsNormalUserAndAnonymous() throws Exception {
        // 无 token：登录拦截器先拦（401）
        mockMvc.perform(get("/api/admin/stats"))
                .andExpect(jsonPath("$.code").value(401));

        // 普通用户已登录：管理员拦截器拦（403 无权访问）
        mockMvc.perform(get("/api/admin/stats").header("Authorization", token(normal)))
                .andExpect(jsonPath("$.code").value(403));

        // 管理员放行
        mockMvc.perform(get("/api/admin/stats").header("Authorization", token(admin)))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.trend.length()").value(7));
    }

    @Test
    void ban_takesEffectOnTokenAndLogin_thenUnbanRestores() throws Exception {
        // 封禁
        mockMvc.perform(put("/api/admin/user/ban/" + normal.getId()).header("Authorization", token(admin)))
                .andExpect(jsonPath("$.code").value(200));

        // 已签发的 token 立即失效（业务 403，不是 401）
        mockMvc.perform(get("/api/user/me").header("Authorization", token(normal)))
                .andExpect(jsonPath("$.code").value(403));

        // 登录被拒
        mockMvc.perform(post("/api/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + normal.getUsername() + "\",\"password\":\"123456\"}"))
                .andExpect(jsonPath("$.code").value(403));

        // 解封后恢复
        mockMvc.perform(put("/api/admin/user/unban/" + normal.getId()).header("Authorization", token(admin)))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(post("/api/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + normal.getUsername() + "\",\"password\":\"123456\"}"))
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void banAdmin_rejected() throws Exception {
        mockMvc.perform(put("/api/admin/user/ban/" + admin.getId()).header("Authorization", token(admin)))
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void bookModeration_offlineOnlineDelete() throws Exception {
        // 有未完成订单时禁止下架/删除
        createOrder();
        mockMvc.perform(put("/api/admin/book/offline/" + book.getId()).header("Authorization", token(admin)))
                .andExpect(jsonPath("$.code").value(400));
        deleteAdmin("/api/admin/book/" + book.getId())
                .andExpect(jsonPath("$.code").value(400));

        // 取消订单（顺带验证订单干预）后可下架
        mockMvc.perform(put("/api/admin/order/cancel/" + orderId).header("Authorization", token(admin)))
                .andExpect(jsonPath("$.code").value(200));
        // 商品随取消回在售
        org.junit.jupiter.api.Assertions.assertEquals(1,
                bookMapper.selectById(book.getId()).getStatus());

        mockMvc.perform(put("/api/admin/book/offline/" + book.getId()).header("Authorization", token(admin)))
                .andExpect(jsonPath("$.code").value(200));
        org.junit.jupiter.api.Assertions.assertEquals(0, bookMapper.selectById(book.getId()).getStatus());

        // 恢复上架
        mockMvc.perform(put("/api/admin/book/online/" + book.getId()).header("Authorization", token(admin)))
                .andExpect(jsonPath("$.code").value(200));
        org.junit.jupiter.api.Assertions.assertEquals(1, bookMapper.selectById(book.getId()).getStatus());

        // 删除（逻辑删除）
        deleteAdmin("/api/admin/book/" + book.getId())
                .andExpect(jsonPath("$.code").value(200));
        org.junit.jupiter.api.Assertions.assertNull(bookMapper.selectById(book.getId()));
        book = null; // 已删，避免 @AfterEach 重复删
    }

    @Test
    void orderIntervention_finishedOrderCannotCancel() throws Exception {
        createOrder();
        // 付款推进到待自提，再完成到终态（下单人是 admin）
        orderService.pay(orderId, admin.getId());
        orderService.finish(orderId, admin.getId());
        mockMvc.perform(put("/api/admin/order/cancel/" + orderId).header("Authorization", token(admin)))
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void stats_returnsCountStructure() throws Exception {
        mockMvc.perform(get("/api/admin/stats").header("Authorization", token(admin)))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.userTotal").isNumber())
                .andExpect(jsonPath("$.data.turnover").isNumber())
                .andExpect(jsonPath("$.data.trend.length()").value(7))
                .andExpect(jsonPath("$.data.trend[6].date").isNotEmpty());
    }

    // ---------- helpers ----------

    private String token(User user) {
        return jwtUtil.generateToken(user.getId(), user.getUsername());
    }

    /** DELETE 在变量名/导入里避歧义，单独包一层 */
    private org.springframework.test.web.servlet.ResultActions deleteAdmin(String url) throws Exception {
        return mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete(url).header("Authorization", token(admin)));
    }

    private User insertUser(String username, int role) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(ENCODER.encode("123456"));
        user.setNickname(username);
        user.setRole(role);
        user.setStatus(1);
        userMapper.insert(user);
        return user;
    }

    private Book insertBook(Long sellerId) {
        Book b = new Book();
        b.setTitle("管理端测试教材");
        b.setPrice(new BigDecimal("12.00"));
        b.setCategory("教材");
        b.setSellerId(sellerId);
        b.setStatus(1);
        b.setViewCount(0);
        b.setVersion(0);
        b.setDeleted(0);
        bookMapper.insert(b);
        return b;
    }

    private void createOrder() {
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setBookId(book.getId());
        Map<String, Object> created = orderService.create(dto, admin.getId());
        orderId = ((Number) created.get("orderId")).longValue();
    }
}
