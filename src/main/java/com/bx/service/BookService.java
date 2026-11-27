package com.bx.service;

import com.bx.dto.BookPublishDTO;

/**
 * 图书服务
 */
public interface BookService {

    /** 发布图书，返回新建图书 id */
    Long publish(BookPublishDTO dto, Long sellerId);
}
