package com.bx.service;

import com.bx.dto.LoginDTO;
import com.bx.dto.RegisterDTO;
import com.bx.entity.User;
import com.bx.vo.LoginVO;

/**
 * 用户服务
 */
public interface UserService {

    /** 注册，返回新用户 id */
    Long register(RegisterDTO dto);

    /** 登录，返回 token + 用户信息 */
    LoginVO login(LoginDTO dto);

    /** 按 id 查用户 */
    User getById(Long id);
}
