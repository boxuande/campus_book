package com.bx.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户信息返回体（不含密码）
 */
@Data
public class UserVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatar;

    private String phone;

    private Integer creditScore;

    /** 角色:0普通用户,1管理员 */
    private Integer role;

    private LocalDateTime createTime;
}
