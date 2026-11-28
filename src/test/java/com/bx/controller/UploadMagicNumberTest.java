package com.bx.controller;

import com.bx.entity.User;
import com.bx.mapper.UserMapper;
import com.bx.util.JwtUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 上传内容校验集成测试：后缀合法但文件头魔数不对的内容必须被拒（防改后缀传任意文件）
 */
@SpringBootTest
@AutoConfigureMockMvc
class UploadMagicNumberTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private UserMapper userMapper;

    private User user;
    private String token;

    @BeforeEach
    void setUp() {
        user = new User();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        user.setUsername("tmag" + suffix);
        user.setPassword("test");
        user.setNickname("magic-test");
        userMapper.insert(user);
        token = jwtUtil.generateToken(user.getId(), user.getUsername());
    }

    @AfterEach
    void cleanUp() {
        if (user != null && user.getId() != null) {
            userMapper.deleteById(user.getId());
        }
    }

    @Test
    void textContentWithJpgSuffix_rejected() throws Exception {
        MockMultipartFile fake =
                new MockMultipartFile("file", "fake.jpg", "image/jpeg", "this is not an image".getBytes());
        mockMvc.perform(multipart("/api/file/upload").file(fake)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.msg").value("文件内容不是有效的图片"));
    }

    @Test
    void gifMagicWithPngSuffix_rejected() throws Exception {
        // GIF 头 "GIF89a"：既不是 JPEG 也不是 PNG 魔数
        MockMultipartFile gif =
                new MockMultipartFile("file", "fake.png", "image/png", "GIF89a1234".getBytes());
        mockMvc.perform(multipart("/api/file/upload").file(gif)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }
}
