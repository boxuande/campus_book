package com.bx.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bx.common.BusinessException;
import com.bx.entity.Book;
import com.bx.entity.Orders;
import com.bx.entity.User;
import com.bx.enums.OrderStatus;
import com.bx.mapper.AdminMapper;
import com.bx.mapper.BookMapper;
import com.bx.mapper.OrdersMapper;
import com.bx.mapper.UserMapper;
import com.bx.service.AdminService;
import com.bx.vo.AdminBookVO;
import com.bx.vo.AdminCountVO;
import com.bx.vo.AdminDayCountVO;
import com.bx.vo.AdminOrderVO;
import com.bx.vo.AdminStatsVO;
import com.bx.vo.AdminUserVO;
import com.bx.vo.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 管理端服务实现
 */
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    /** 图书状态文字：0已下架 / 1在售中 / 2已售出（与 BookServiceImpl.STATUS_TEXT 一致） */
    private static final Map<Integer, String> BOOK_STATUS_TEXT = Map.of(
            0, "已下架", 1, "在售中", 2, "已售出");

    private static final DateTimeFormatter TREND_DATE = DateTimeFormatter.ofPattern("MM-dd");

    private final AdminMapper adminMapper;
    private final UserMapper userMapper;
    private final BookMapper bookMapper;
    private final OrdersMapper ordersMapper;

    @Override
    public AdminStatsVO stats() {
        AdminStatsVO vo = new AdminStatsVO();
        vo.setUserTotal(adminMapper.countUsers());
        vo.setUserBanned(adminMapper.countBannedUsers());

        // 图书/订单按状态分组计数，缺的状态补零
        Map<Integer, Long> bookCounts = adminMapper.countBookByStatus().stream()
                .collect(Collectors.toMap(AdminCountVO::getStatus, AdminCountVO::getCnt));
        vo.setBookOnSale(bookCounts.getOrDefault(1, 0L));
        vo.setBookOffline(bookCounts.getOrDefault(0, 0L));
        vo.setBookSold(bookCounts.getOrDefault(2, 0L));

        Map<Integer, Long> orderCounts = adminMapper.countOrderByStatus().stream()
                .collect(Collectors.toMap(AdminCountVO::getStatus, AdminCountVO::getCnt));
        vo.setOrderUnpaid(orderCounts.getOrDefault(0, 0L));
        vo.setOrderToPickup(orderCounts.getOrDefault(1, 0L));
        vo.setOrderFinished(orderCounts.getOrDefault(2, 0L));
        vo.setOrderCancelled(orderCounts.getOrDefault(3, 0L));

        vo.setTurnover(adminMapper.sumTurnover());
        vo.setTodayNewUsers(adminMapper.countTodayNewUsers());
        vo.setTodayNewOrders(adminMapper.countTodayNewOrders());
        vo.setTrend(buildTrend());
        return vo;
    }

    /** 近 7 天趋势：两个 GROUP BY 结果合并到连续日期轴，无数据的日期补零 */
    private List<AdminStatsVO.DayTrend> buildTrend() {
        Map<LocalDate, Long> userMap = adminMapper.countUserByDay().stream()
                .collect(Collectors.toMap(AdminDayCountVO::getDate, AdminDayCountVO::getCnt));
        Map<LocalDate, Long> orderMap = adminMapper.countOrderByDay().stream()
                .collect(Collectors.toMap(AdminDayCountVO::getDate, AdminDayCountVO::getCnt));

        LocalDate today = LocalDate.now();
        List<AdminStatsVO.DayTrend> trend = new ArrayList<>(7);
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            AdminStatsVO.DayTrend item = new AdminStatsVO.DayTrend();
            item.setDate(day.format(TREND_DATE));
            item.setNewUsers(userMap.getOrDefault(day, 0L));
            item.setNewOrders(orderMap.getOrDefault(day, 0L));
            trend.add(item);
        }
        return trend;
    }

    @Override
    public PageResult<AdminUserVO> userList(String keyword, Integer status, Integer pageNum, Integer pageSize) {
        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 10 : pageSize;
        size = Math.min(size, 50);

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .like(keywordNotBlank(keyword), User::getUsername, keyword)
                .or(keywordNotBlank(keyword), w -> w.like(User::getNickname, keyword))
                .eq(status != null, User::getStatus, status)
                .orderByDesc(User::getCreateTime);
        Page<User> result = userMapper.selectPage(new Page<>(page, size), wrapper);

        List<AdminUserVO> voList = result.getRecords().stream()
                .map(this::toUserVO)
                .collect(Collectors.toList());
        return new PageResult<>(voList, result.getTotal(), page, size);
    }

    @Override
    public void banUser(Long userId) {
        User user = requireUser(userId);
        if (user.getRole() != null && user.getRole() == 1) {
            throw new BusinessException(403, "不能操作管理员账号");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            return; // 已封禁，幂等返回
        }
        User change = new User();
        change.setId(userId);
        change.setStatus(0);
        userMapper.updateById(change);
    }

    @Override
    public void unbanUser(Long userId) {
        User user = requireUser(userId);
        if (user.getStatus() != null && user.getStatus() == 1) {
            return; // 未封禁，幂等返回
        }
        User change = new User();
        change.setId(userId);
        change.setStatus(1);
        userMapper.updateById(change);
    }

    @Override
    public PageResult<AdminBookVO> bookList(String keyword, Integer status, String category,
                                            Integer pageNum, Integer pageSize) {
        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 10 : pageSize;
        size = Math.min(size, 50);

        LambdaQueryWrapper<Book> wrapper = new LambdaQueryWrapper<Book>()
                .like(keywordNotBlank(keyword), Book::getTitle, keyword)
                .eq(status != null, Book::getStatus, status)
                .eq(category != null && !category.isBlank(), Book::getCategory, category)
                .orderByDesc(Book::getCreateTime);
        Page<Book> result = bookMapper.selectPage(new Page<>(page, size), wrapper);

        // 批量填卖家昵称：一次 IN 查询 + Map 映射（模式同 BookServiceImpl.list）
        List<Book> records = result.getRecords();
        Map<Long, User> sellerMap = Collections.emptyMap();
        if (!records.isEmpty()) {
            Set<Long> sellerIds = records.stream().map(Book::getSellerId).collect(Collectors.toSet());
            sellerMap = userMapper.selectBatchIds(sellerIds).stream()
                    .collect(Collectors.toMap(User::getId, Function.identity()));
        }
        Map<Long, User> finalSellerMap = sellerMap;

        List<AdminBookVO> voList = records.stream()
                .map(book -> toBookVO(book, finalSellerMap.get(book.getSellerId())))
                .collect(Collectors.toList());
        return new PageResult<>(voList, result.getTotal(), page, size);
    }

    @Override
    public void offlineBook(Long bookId) {
        Book book = requireBook(bookId);
        if (book.getStatus() != null && book.getStatus() == 2) {
            throw new BusinessException("已售出商品无需下架");
        }
        // 有未完成订单（待付款/待自提）不能下架，需先处理订单
        Long pending = ordersMapper.selectCount(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getBookId, bookId)
                .in(Orders::getStatus, List.of(0, 1)));
        if (pending > 0) {
            throw new BusinessException("该商品有未完成订单，请先处理订单");
        }
        if (book.getStatus() != null && book.getStatus() == 0) {
            return; // 已下架，幂等返回
        }
        Book change = new Book();
        change.setId(book.getId());
        change.setStatus(0);
        bookMapper.updateById(change);
    }

    @Override
    public void onlineBook(Long bookId) {
        Book book = requireBook(bookId);
        if (book.getStatus() != null && book.getStatus() == 2) {
            throw new BusinessException("已售出商品不可上架");
        }
        if (book.getStatus() != null && book.getStatus() == 1) {
            return; // 已在售，幂等返回
        }
        Book change = new Book();
        change.setId(book.getId());
        change.setStatus(1);
        bookMapper.updateById(change);
    }

    @Override
    public void deleteBook(Long bookId) {
        Book book = requireBook(bookId);
        // 有未完成订单（待付款/待自提）不能删除，与下架同一约束
        Long pending = ordersMapper.selectCount(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getBookId, bookId)
                .in(Orders::getStatus, List.of(0, 1)));
        if (pending > 0) {
            throw new BusinessException("该商品有未完成订单，无法删除");
        }
        // @TableLogic：deleteById 实际执行 UPDATE deleted=1
        bookMapper.deleteById(book.getId());
    }

    @Override
    public PageResult<AdminOrderVO> orderList(Integer status, String orderNo, Integer pageNum, Integer pageSize) {
        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 10 : pageSize;
        size = Math.min(size, 50);

        // orderNo 归一：前端可能不传（null），条件表达式里不能直接 .trim()
        String orderNoPrefix = orderNo != null ? orderNo.trim() : null;
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<Orders>()
                .eq(status != null, Orders::getStatus, status)
                .likeRight(orderNoPrefix != null && !orderNoPrefix.isBlank(),
                        Orders::getOrderNo, orderNoPrefix)
                .orderByDesc(Orders::getCreateTime);
        Page<Orders> result = ordersMapper.selectPage(new Page<>(page, size), wrapper);

        // 批量填买卖双方昵称：一次 IN 查询 + Map 映射
        List<Orders> records = result.getRecords();
        Map<Long, User> userMap = Collections.emptyMap();
        if (!records.isEmpty()) {
            Set<Long> userIds = records.stream()
                    .flatMap(o -> Stream.of(o.getBuyerId(), o.getSellerId()))
                    .collect(Collectors.toSet());
            userMap = userMapper.selectBatchIds(userIds).stream()
                    .collect(Collectors.toMap(User::getId, Function.identity()));
        }
        Map<Long, User> finalUserMap = userMap;

        List<AdminOrderVO> voList = records.stream()
                .map(order -> toOrderVO(order, finalUserMap))
                .collect(Collectors.toList());
        return new PageResult<>(voList, result.getTotal(), page, size);
    }

    private User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return user;
    }

    private Book requireBook(Long bookId) {
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new BusinessException("商品不存在");
        }
        return book;
    }

    private boolean keywordNotBlank(String keyword) {
        return keyword != null && !keyword.isBlank();
    }

    private AdminUserVO toUserVO(User user) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setPhone(user.getPhone());
        vo.setCreditScore(user.getCreditScore());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }

    private AdminBookVO toBookVO(Book book, User seller) {
        AdminBookVO vo = new AdminBookVO();
        vo.setId(book.getId());
        vo.setTitle(book.getTitle());
        vo.setDescription(book.getDescription());
        vo.setPrice(book.getPrice());
        vo.setOriginalPrice(book.getOriginalPrice());
        vo.setCoverImg(book.getCoverImg());
        vo.setCategory(book.getCategory());
        vo.setSellerId(book.getSellerId());
        if (seller != null) {
            vo.setSellerNickname(seller.getNickname());
        }
        vo.setStatus(book.getStatus());
        vo.setStatusText(BOOK_STATUS_TEXT.getOrDefault(
                book.getStatus() == null ? -1 : book.getStatus(), "未知"));
        vo.setViewCount(book.getViewCount());
        vo.setCreateTime(book.getCreateTime());
        return vo;
    }

    private AdminOrderVO toOrderVO(Orders order, Map<Long, User> userMap) {
        AdminOrderVO vo = new AdminOrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setBookId(order.getBookId());
        vo.setBookTitle(order.getBookTitle());
        vo.setBookCoverImg(order.getBookCoverImg());
        vo.setAmount(order.getAmount());
        OrderStatus status = OrderStatus.of(order.getStatus());
        vo.setStatus(status.getCode());
        vo.setStatusText(status.getDesc());
        vo.setRemark(order.getRemark());
        vo.setCreateTime(order.getCreateTime());
        vo.setFinishTime(order.getFinishTime());

        User buyer = userMap.get(order.getBuyerId());
        if (buyer != null) {
            vo.setBuyerId(buyer.getId());
            vo.setBuyerNickname(buyer.getNickname());
        }
        User seller = userMap.get(order.getSellerId());
        if (seller != null) {
            vo.setSellerId(seller.getId());
            vo.setSellerNickname(seller.getNickname());
        }
        return vo;
    }
}
