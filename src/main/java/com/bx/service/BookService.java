package com.bx.service;

import com.bx.dto.BookPublishDTO;
import com.bx.dto.BookQueryDTO;
import com.bx.entity.Book;
import com.bx.vo.BookDetailVO;
import com.bx.vo.BookVO;
import com.bx.vo.MyBookVO;
import com.bx.vo.PageResult;

/**
 * 图书服务
 */
public interface BookService {

    /** 发布图书，返回新建图书 id */
    Long publish(BookPublishDTO dto, Long sellerId);

    /** 分页查询在售图书 */
    PageResult<BookVO> list(BookQueryDTO dto);

    /** 图书详情；loginUserId 为空表示未登录，不返回卖家电话 */
    BookDetailVO detail(Long id, Long loginUserId);

    /** 校验商品存在且属于该用户，返回商品实体供复用 */
    Book checkOwner(Long bookId, Long userId);

    /** 编辑商品（部分更新，已售出不可编辑） */
    void updateBook(Long bookId, Long userId, com.bx.dto.BookUpdateDTO dto);

    /** 下架商品（有未完成订单不可下架） */
    void offline(Long bookId, Long userId);

    /** 重新上架（仅已下架商品） */
    void online(Long bookId, Long userId);

    /** 标记商品已售出 */
    void markSold(Long bookId, Long userId);

    /** 删除商品（逻辑删除；有未完成订单不可删除） */
    void delete(Long bookId, Long userId);

    /** 我发布的图书列表（按 create_time 倒序，status 可筛选） */
    PageResult<MyBookVO> myBooks(Long sellerId, Integer pageNum, Integer pageSize, Integer status);
}
