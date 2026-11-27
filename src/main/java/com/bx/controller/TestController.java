package com.bx.controller;

import com.bx.common.BusinessException;
import com.bx.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 临时验收接口
 */
@RestController
public class TestController {

    @GetMapping("/test/exception")
    public Result<Void> testException() {
        throw new BusinessException("测试业务异常");
    }

    @GetMapping("/test/exception-code")
    public Result<Void> testExceptionWithCode() {
        throw new BusinessException(401, "未登录测试");
    }
}
