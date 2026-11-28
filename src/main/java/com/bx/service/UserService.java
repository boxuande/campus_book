package com.bx.service;

import com.bx.dto.LoginDTO;
import com.bx.dto.RegisterDTO;
import com.bx.dto.UpdatePasswordDTO;
import com.bx.dto.UpdateUserDTO;
import com.bx.entity.User;
import com.bx.vo.LoginVO;
import com.bx.vo.UserVO;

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

    /** 更新资料（仅更新提供的字段），返回更新后的用户信息 */
    UserVO updateProfile(Long userId, UpdateUserDTO dto);

    /** 修改密码：校验旧密码后更新，返回新 token + 用户信息（旧 token 无黑名单仍有效，前端需强制重新登录） */
    LoginVO updatePassword(Long userId, UpdatePasswordDTO dto);
}
