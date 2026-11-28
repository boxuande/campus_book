package com.bx.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bx.common.BusinessException;
import com.bx.dto.LoginDTO;
import com.bx.dto.RegisterDTO;
import com.bx.dto.UpdatePasswordDTO;
import com.bx.dto.UpdateUserDTO;
import com.bx.entity.User;
import com.bx.mapper.UserMapper;
import com.bx.service.UserService;
import com.bx.util.JwtUtil;
import com.bx.vo.LoginVO;
import com.bx.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 用户服务实现
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public Long register(RegisterDTO dto) {
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setPhone(dto.getPhone());
        user.setCreditScore(100);
        user.setDeleted(0);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册同名用户撞唯一索引
            throw new BusinessException("用户名已存在");
        }
        return user.getId();
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被封禁，如有疑问请联系管理员");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getUsername());
        LoginVO loginVO = new LoginVO();
        loginVO.setToken(token);
        loginVO.setUser(toVO(user));
        return loginVO;
    }

    @Override
    public User getById(Long id) {
        return userMapper.selectById(id);
    }

    @Override
    public UserVO updateProfile(Long userId, UpdateUserDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "请先登录");
        }

        // 只把提供的字段放进 change，避免整实体回写覆盖并发变更
        User change = new User();
        change.setId(userId);
        boolean changed = false;
        if (dto.getNickname() != null && !dto.getNickname().isBlank()) {
            change.setNickname(dto.getNickname().trim());
            changed = true;
        }
        if (dto.getAvatar() != null && !dto.getAvatar().isBlank()) {
            change.setAvatar(dto.getAvatar());
            changed = true;
        }
        if (dto.getPhone() != null && !dto.getPhone().isBlank()) {
            change.setPhone(dto.getPhone());
            changed = true;
        }
        if (!changed) {
            return toVO(user);
        }
        userMapper.updateById(change);
        return toVO(userMapper.selectById(userId));
    }

    @Override
    public LoginVO updatePassword(Long userId, UpdatePasswordDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "请先登录");
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException("旧密码不正确");
        }

        User change = new User();
        change.setId(userId);
        change.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userMapper.updateById(change);

        // 签发新 token；旧 token 无黑名单仍有效，前端改密成功后应强制重新登录
        String token = jwtUtil.generateToken(user.getId(), user.getUsername());
        LoginVO loginVO = new LoginVO();
        loginVO.setToken(token);
        loginVO.setUser(toVO(user));
        return loginVO;
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setPhone(user.getPhone());
        vo.setCreditScore(user.getCreditScore());
        vo.setRole(user.getRole());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }
}
