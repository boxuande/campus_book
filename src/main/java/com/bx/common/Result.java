package com.bx.common;

import lombok.Data;

/**
 * 统一返回体
 */
@Data
public class Result<T> {

    /** 200成功 / 400参数错 / 401未登录 / 403无权限 / 500服务器错 */
    private Integer code;

    /** 提示信息 */
    private String msg;

    /** 业务数据 */
    private T data;

    public static <T> Result<T> ok() {
        return build(200, "成功", null);
    }

    public static <T> Result<T> ok(T data) {
        return build(200, "成功", data);
    }

    public static <T> Result<T> fail(String msg) {
        return build(400, msg, null);
    }

    public static <T> Result<T> fail(Integer code, String msg) {
        return build(code, msg, null);
    }

    private static <T> Result<T> build(Integer code, String msg, T data) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMsg(msg);
        result.setData(data);
        return result;
    }
}
