package com.bx.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 图书实体，对应 book 表
 */
@Data
@TableName("book")
public class Book {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String description;

    private BigDecimal price;

    private BigDecimal originalPrice;

    private String coverImg;

    /** 分类:教材/考研/小说/其他 */
    private String category;

    private Long sellerId;

    /** 状态:0下架,1在售,2已售出 */
    private Integer status;

    private Integer viewCount;

    /**
     * 乐观锁版本号。
     * 注意：商品扣减/释放走手写条件 UPDATE（BookMapper.markSoldWithLock / releaseToSelling），
     * 此字段只做来源数据，不启用 @Version 注解，避免与手写锁双重自增。
     */
    private Integer version;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
