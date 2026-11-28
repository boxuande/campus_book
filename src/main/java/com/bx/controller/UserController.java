package com.bx.controller;

import com.bx.common.BusinessException;
import com.bx.common.Result;
import com.bx.dto.LoginDTO;
import com.bx.dto.RegisterDTO;
import com.bx.dto.UpdatePasswordDTO;
import com.bx.dto.UpdateUserDTO;
import com.bx.service.UserService;
import com.bx.util.JwtUtil;
import com.bx.util.UserContext;
import com.bx.vo.LoginVO;
import com.bx.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户接口
 */
@Validated
@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    public UserController(UserService userService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
    }

    /** 注册 */
    @PostMapping("/register")
    public Result<Long> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.ok(userService.register(dto));
    }

    /** 登录，返回 token + 用户信息 */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.ok(userService.login(dto));
    }

    /** 当前登录用户信息，请求头 Authorization 携带 token */
    @GetMapping("/me")
    public Result<UserVO> me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization == null || authorization.isBlank()) {
            throw new BusinessException(401, "请先登录");
        }
        // 兼容 "Bearer xxx" 与裸 token 两种传法
        String token = authorization.startsWith("Bearer ")
                ? authorization.substring(7) : authorization;
        Long userId = jwtUtil.parseToken(token);

        com.bx.entity.User user = userService.getById(userId);
        if (user == null) {
            throw new BusinessException(401, "请先登录");
        }
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setPhone(user.getPhone());
        vo.setCreditScore(user.getCreditScore());
        vo.setRole(user.getRole());
        vo.setCreateTime(user.getCreateTime());
        return Result.ok(vo);
    }

    /** 更新资料（昵称/头像/手机号，仅更新提供的字段） */
    @PutMapping("/update")
    public Result<UserVO> update(@Valid @RequestBody UpdateUserDTO dto) {
        Long userId = requireLogin();
        return Result.ok(userService.updateProfile(userId, dto));
    }

    /** 修改密码：校验旧密码，返回新 token + 用户信息（前端应强制重新登录） */
    @PutMapping("/password")
    public Result<LoginVO> updatePassword(@Valid @RequestBody UpdatePasswordDTO dto) {
        Long userId = requireLogin();
        return Result.ok(userService.updatePassword(userId, dto));
    }

    private Long requireLogin() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        return userId;
    }
}
