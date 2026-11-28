package com.bx.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端用户列表项返回体
 */
@Data
public class AdminUserVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatar;

    private String phone;

    private Integer creditScore;

    /** 角色:0普通用户,1管理员 */
    private Integer role;

    /** 账号状态:1正常,0封禁 */
    private Integer status;

    private LocalDateTime createTime;
}
