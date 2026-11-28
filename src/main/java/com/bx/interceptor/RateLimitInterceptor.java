package com.bx.interceptor;

import com.bx.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 登录/注册接口 IP 限流：固定窗口，每 IP 每 60 秒最多 10 次，防暴力试密码/刷注册。
 * 拦截器挂在 JwtInterceptor 之前的独立路径上，HTTP 恒 200、业务体 code=429（与项目约定一致）。
 */
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final int LIMIT = 10;
    private static final long WINDOW_MILLIS = 60_000L;
    /** Map 超过该大小时惰性清理过期窗口，防止长期运行下无限膨胀 */
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final ObjectMapper objectMapper;
    /** key=客户端IP */
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimitInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String ip = clientIp(request);
        long now = System.currentTimeMillis();
        Window window = windows.compute(ip, (k, w) ->
                w == null || now - w.startMillis >= WINDOW_MILLIS ? new Window(now) : w);
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.entrySet().removeIf(e -> now - e.getValue().startMillis >= WINDOW_MILLIS);
        }
        if (window.count.incrementAndGet() > LIMIT) {
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType("application/json;charset=UTF-8");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(objectMapper.writeValueAsString(Result.fail(429, "操作过于频繁，请稍后再试")));
            return false;
        }
        return true;
    }

    /** 经反向代理时取 X-Forwarded-For 首段，直连取 remoteAddr */
    private String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    /** 一个限流窗口：起始时间 + 已计数 */
    private static final class Window {
        private final long startMillis;
        private final AtomicInteger count = new AtomicInteger();

        private Window(long startMillis) {
            this.startMillis = startMillis;
        }
    }
}
