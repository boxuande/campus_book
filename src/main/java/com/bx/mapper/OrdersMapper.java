package com.bx.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bx.entity.Orders;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单 Mapper
 */
@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {
}
