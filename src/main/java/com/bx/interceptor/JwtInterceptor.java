package com.bx.interceptor;

import com.bx.common.Result;
import com.bx.entity.User;
import com.bx.mapper.UserMapper;
import com.bx.util.JwtUtil;
import com.bx.util.UserContext;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 登录拦截器：校验 Authorization 头里的 JWT，拦截 /api/** 下需登录的接口。
 * 每请求回查一次用户：封禁即时生效（status=0 拒绝 403），注销用户的残留 token 失效（401）
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;

    public JwtInterceptor(JwtUtil jwtUtil, UserMapper userMapper, ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.userMapper = userMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // CORS 预检不带 Authorization，交给 Spring 的 PreFlightHandler 处理
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authorization = request.getHeader("Authorization");
        if (authorization == null || authorization.isBlank()) {
            return reject(response, 401, "请先登录");
        }
        String token = authorization.startsWith("Bearer ")
                ? authorization.substring(7) : authorization;
        Long userId;
        try {
            userId = jwtUtil.parseToken(token);
        } catch (Exception e) {
            return reject(response, 401, "请先登录");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            // 账号已注销，token 仍在有效期内
            return reject(response, 401, "请先登录");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            return reject(response, 403, "账号已被封禁，如有疑问请联系管理员");
        }
        UserContext.set(userId, user.getRole());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        UserContext.clear();
    }

    /** 写出业务错误码的 Result JSON */
    private boolean reject(HttpServletResponse response, int code, String msg) throws Exception {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(code, msg)));
        return false;
    }
}
