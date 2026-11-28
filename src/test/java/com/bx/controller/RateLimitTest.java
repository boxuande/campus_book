package com.bx.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 登录接口限流集成测试：同一 IP 60 秒窗口内第 11 次起返回 429。
 * 用 TEST-NET 专用 IP（192.0.2.77）避免污染真实访问 IP 的窗口。
 */
@SpringBootTest
@AutoConfigureMockMvc
class RateLimitTest {

    private static final String TEST_IP = "192.0.2.77";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void eleventhLoginWithinWindow_returns429() throws Exception {
        for (int i = 1; i <= 10; i++) {
            mockMvc.perform(withIp(post("/api/user/login"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"no_such_user_rl\",\"password\":\"wrong123\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }
        mockMvc.perform(withIp(post("/api/user/login"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"no_such_user_rl\",\"password\":\"wrong123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(429));
    }

    /** 把请求的来源 IP 固定为 TEST-NET 地址，独立于真实客户端 */
    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder withIp(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder) {
        return builder.with(request -> {
            request.setRemoteAddr(TEST_IP);
            return request;
        });
    }
}
