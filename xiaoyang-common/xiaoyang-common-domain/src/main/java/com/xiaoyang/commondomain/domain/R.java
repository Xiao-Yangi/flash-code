package com.xiaoyang.commondomain.domain;

import lombok.Data;

@Data
public class R<T> {

    // 状态码
    private int code;

    // 响应消息
    private String msg;

    // 响应数据
    private T data;

    /**
     * 成功响应
     * @return
     * @param <T>
     */
    public static <T> R<T> ok() {
        return restResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMsg(), null);
    }

    /**
     * 成功响应
     * @param data
     * @return
     * @param <T>
     */
    public static <T> R<T> ok(T data) {
        return restResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMsg(), data);
    }

    /**
     * 成功响应
     * @param msg
     * @param data
     * @return
     * @param <T>
     */
    public static <T> R<T> ok(String msg, T data) {
        return restResult(ResultCode.SUCCESS.getCode(), msg, data);
    }

    /**
     * 失败响应
     * @return
     * @param <T>
     */
    public static <T> R<T> fail() {
        return restResult(ResultCode.ERROR.getCode(), ResultCode.ERROR.getMsg(), null);
    }

    /**
     * 失败响应
     * @param msg
     * @return
     * @param <T>
     */
    public static <T> R<T> fail(String msg) {
        return restResult(ResultCode.ERROR.getCode(), msg, null);
    }

    /**
     * 失败响应
     * @param code
     * @param msg
     * @return
     * @param <T>
     */
    public static <T> R<T> fail(int code, String msg) {
        return restResult(code, msg, null);
    }

    /**
     * 失败响应
     * @param data
     * @return
     * @param <T>
     */
    public static <T> R<T> fail(T data) {
        return restResult(ResultCode.ERROR.getCode(), ResultCode.ERROR.getMsg(), data);
    }

    /**
     * 失败响应
     * @param msg
     * @param data
     * @return
     * @param <T>
     */
    public static <T> R<T> fail(String msg, T data) {
        return restResult(ResultCode.ERROR.getCode(), msg, data);
    }

    /**
     * 封装响应结果
     * @param code
     * @param msg
     * @param data
     * @return
     * @param <T>
     */
    private static <T> R<T> restResult(int code, String msg, T data) {
        R<T> r = new R<>();
        r.setCode(code);
        r.setMsg(msg);
        r.setData(data);
        return r;
    }
}
