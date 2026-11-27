package com.bx.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bx.common.BusinessException;
import com.bx.dto.BookPublishDTO;
import com.bx.dto.BookQueryDTO;
import com.bx.entity.Book;
import com.bx.entity.User;
import com.bx.mapper.BookMapper;
import com.bx.mapper.UserMapper;
import com.bx.service.BookService;
import com.bx.vo.BookDetailVO;
import com.bx.vo.BookVO;
import com.bx.vo.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 图书服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {

    private static final Set<String> CATEGORIES = Set.of("教材", "考研", "小说", "其他");

    /** 排序白名单：sortBy → 列名，防 SQL 注入 */
    private static final Map<String, String> SORT_MAP = Map.of(
            "newest", "create_time DESC",
            "price_asc", "price ASC",
            "price_desc", "price DESC");

    private final BookMapper bookMapper;
    private final UserMapper userMapper;

    @Override
    public Long publish(BookPublishDTO dto, Long sellerId) {
        // 分类只允许四个固定值
        if (!CATEGORIES.contains(dto.getCategory())) {
            throw new BusinessException("分类必须是教材/考研/小说/其他之一");
        }

        Book book = new Book();
        book.setTitle(dto.getTitle());
        book.setDescription(dto.getDescription());
        book.setPrice(dto.getPrice());
        book.setOriginalPrice(dto.getOriginalPrice());
        book.setCoverImg(dto.getCoverImg());
        book.setCategory(dto.getCategory());
        book.setSellerId(sellerId);
        book.setStatus(1);      // 在售
        book.setViewCount(0);
        book.setVersion(0);
        book.setDeleted(0);
        bookMapper.insert(book);
        return book.getId();
    }

    @Override
    public PageResult<BookVO> list(BookQueryDTO dto) {
        // 参数归一
        int pageNum = dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
        int pageSize = dto.getPageSize() == null || dto.getPageSize() < 1 ? 12 : dto.getPageSize();
        pageSize = Math.min(pageSize, 50);
        // 排序白名单兜底 newest（sortColumn 一定来自 SORT_MAP，无注入面）
        String sortColumn = dto.getSortBy() != null ? SORT_MAP.get(dto.getSortBy()) : null;
        if (sortColumn == null) {
            sortColumn = SORT_MAP.get("newest");
        }

        // 条件组装：只查在售商品（deleted=0 由 @TableLogic 自动追加）
        LambdaQueryWrapper<Book> wrapper = new LambdaQueryWrapper<Book>()
                .eq(Book::getStatus, 1)
                .like(keywordNotBlank(dto.getKeyword()), Book::getTitle, dto.getKeyword())
                .or(keywordNotBlank(dto.getKeyword()), w -> w.like(Book::getDescription, dto.getKeyword()))
                .eq(dto.getCategory() != null && !dto.getCategory().isBlank(),
                        Book::getCategory, dto.getCategory())
                .ge(dto.getMinPrice() != null, Book::getPrice, dto.getMinPrice())
                .le(dto.getMaxPrice() != null, Book::getPrice, dto.getMaxPrice())
                .last("ORDER BY " + sortColumn);

        Page<Book> page = bookMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);

        // 批量填卖家：一次 IN 查询 + Map 映射，不循环单条查
        List<Book> records = page.getRecords();
        Map<Long, User> sellerMap = Collections.emptyMap();
        if (!records.isEmpty()) {
            Set<Long> sellerIds = records.stream()
                    .map(Book::getSellerId)
                    .collect(Collectors.toSet());
            sellerMap = userMapper.selectBatchIds(sellerIds).stream()
                    .collect(Collectors.toMap(User::getId, Function.identity()));
        }
        Map<Long, User> finalSellerMap = sellerMap;

        List<BookVO> voList = records.stream()
                .map(book -> toVO(book, finalSellerMap.get(book.getSellerId())))
                .collect(Collectors.toList());

        return new PageResult<>(voList, page.getTotal(), pageNum, pageSize);
    }

    @Override
    public BookDetailVO detail(Long id, Long loginUserId) {
        // 查商品（deleted=0 由 @TableLogic 自动追加）
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new BusinessException("商品不存在或已下架");
        }

        // 浏览量自增：原子 UPDATE 且不在事务里，失败不影响主流程
        try {
            bookMapper.incrementViewCount(id);
            book.setViewCount(book.getViewCount() + 1); // 返回值展示用
        } catch (Exception e) {
            log.warn("浏览量自增失败, bookId={}", id, e);
        }

        // 卖家信息
        User seller = userMapper.selectById(book.getSellerId());

        BookDetailVO vo = new BookDetailVO();
        vo.setId(book.getId());
        vo.setTitle(book.getTitle());
        vo.setPrice(book.getPrice());
        vo.setCoverImg(book.getCoverImg());
        vo.setCategory(book.getCategory());
        vo.setViewCount(book.getViewCount());
        vo.setCreateTime(book.getCreateTime());
        vo.setSellerId(book.getSellerId());
        vo.setDescription(book.getDescription());
        vo.setOriginalPrice(book.getOriginalPrice());
        vo.setStatus(book.getStatus());
        if (seller != null) {
            vo.setSellerNickname(seller.getNickname());
            vo.setSellerAvatar(seller.getAvatar());
            // 只有登录用户才能看到卖家电话
            if (loginUserId != null) {
                vo.setSellerPhone(seller.getPhone());
            }
        }
        return vo;
    }

    private boolean keywordNotBlank(String keyword) {
        return keyword != null && !keyword.isBlank();
    }

    private BookVO toVO(Book book, User seller) {
        BookVO vo = new BookVO();
        vo.setId(book.getId());
        vo.setTitle(book.getTitle());
        vo.setPrice(book.getPrice());
        vo.setCoverImg(book.getCoverImg());
        vo.setCategory(book.getCategory());
        vo.setViewCount(book.getViewCount());
        vo.setCreateTime(book.getCreateTime());
        vo.setSellerId(book.getSellerId());
        if (seller != null) {
            vo.setSellerNickname(seller.getNickname());
            vo.setSellerAvatar(seller.getAvatar());
        }
        return vo;
    }
}
