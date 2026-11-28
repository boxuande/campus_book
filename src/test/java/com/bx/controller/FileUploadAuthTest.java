package com.bx.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 文件上传鉴权集成测试。
 * /api/file/upload 已从 JwtInterceptor 白名单移除：无 token / 坏 token 必须被拦下
 * （后端约定 HTTP 恒 200，登录态问题以业务体 code=401 返回）
 */
@SpringBootTest
@AutoConfigureMockMvc
class FileUploadAuthTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void uploadWithoutToken_rejectedWith401() throws Exception {
        // 无文件也可：拦截器先于控制器参数解析，请求到不了 FileController
        mockMvc.perform(multipart("/api/file/upload"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void uploadWithInvalidToken_rejectedWith401() throws Exception {
        mockMvc.perform(multipart("/api/file/upload")
                        .header("Authorization", "Bearer invalid.token.value"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401));
    }
}
