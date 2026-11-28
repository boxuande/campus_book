package com.bx.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 资料更新请求参数：三个字段都选填，仅更新提供的字段
 */
@Data
public class UpdateUserDTO {

    @Size(min = 1, max = 32, message = "昵称长度需在1-32位之间")
    private String nickname;

    /** 头像 URL（上传接口返回的 /uploads/... 相对路径） */
    @Size(max = 255, message = "头像URL过长")
    private String avatar;

    /** 手机号选填，填则需为 1 开头的 11 位数字（与注册校验一致） */
    @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确")
    private String phone;
}
