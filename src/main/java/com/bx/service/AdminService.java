package com.bx.service;

import com.bx.vo.AdminStatsVO;
import com.bx.vo.AdminUserVO;
import com.bx.vo.AdminBookVO;
import com.bx.vo.AdminOrderVO;
import com.bx.vo.PageResult;

/**
 * 管理端服务：数据概览 / 用户封禁 / 图书审核 / 订单干预
 */
public interface AdminService {

    /** 数据概览 */
    AdminStatsVO stats();

    /** 用户列表（keyword 模糊匹配用户名/昵称，status 筛选账号状态） */
    PageResult<AdminUserVO> userList(String keyword, Integer status, Integer pageNum, Integer pageSize);

    /** 封禁用户（管理员账号不可封禁） */
    void banUser(Long userId);

    /** 解封用户 */
    void unbanUser(Long userId);

    /** 全量图书列表（keyword 模糊书名，status/category 筛选） */
    PageResult<AdminBookVO> bookList(String keyword, Integer status, String category,
                                     Integer pageNum, Integer pageSize);

    /** 管理员下架图书（有未完成订单或已售出时拒绝） */
    void offlineBook(Long bookId);

    /** 管理员恢复上架 */
    void onlineBook(Long bookId);

    /** 管理员删除图书（逻辑删除，有未完成订单时拒绝） */
    void deleteBook(Long bookId);

    /** 全量订单列表（status 筛选 + orderNo 前缀查询） */
    PageResult<AdminOrderVO> orderList(Integer status, String orderNo, Integer pageNum, Integer pageSize);
}
