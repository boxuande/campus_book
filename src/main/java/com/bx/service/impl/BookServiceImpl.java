package com.bx.service.impl;

import com.bx.common.BusinessException;
import com.bx.dto.BookPublishDTO;
import com.bx.entity.Book;
import com.bx.mapper.BookMapper;
import com.bx.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * 图书服务实现
 */
@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {

    private static final Set<String> CATEGORIES = Set.of("教材", "考研", "小说", "其他");

    private final BookMapper bookMapper;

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
}
