package com.bx.service;

import com.bx.dto.BookPublishDTO;
import com.bx.dto.BookQueryDTO;
import com.bx.vo.BookDetailVO;
import com.bx.vo.BookVO;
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
}
