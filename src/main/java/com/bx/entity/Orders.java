package com.bx.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体，对应 orders 表
 */
@Data
@TableName("orders")
public class Orders {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 订单号，唯一 */
    private String orderNo;

    private Long bookId;

    private Long buyerId;

    private Long sellerId;

    private BigDecimal amount;

    /** 商品快照：下单时的书名（商品删除/改名后订单展示不失效） */
    private String bookTitle;

    /** 商品快照：下单时的封面 */
    private String bookCoverImg;

    /** 状态:0待付款,1待自提,2已完成,3已取消 */
    private Integer status;

    private String pickupCode;

    private String remark;

    /** 乐观锁版本号（不启用 @Version 注解，订单并发控制集中在商品扣减的条件 UPDATE） */
    private Integer version;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    private LocalDateTime finishTime;
}
