package com.xiaoyang.commondomain.exception;

import com.xiaoyang.commondomain.domain.ResultCode;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ServiceException extends RuntimeException {

    private int code; // 错误码

    private String message; // 错误信息

    /**
     * 响应构造异常
     * @param resultCode
     */
    public ServiceException(ResultCode resultCode) {
        this.code = resultCode.getCode();
        this.message = resultCode.getMsg();
    }

    /**
     * 消息构造异常
     * @param message 异常消息
     */
    public ServiceException(String message) {
        this.code = ResultCode.ERROR.getCode(); // 默认错误码
        this.message = message;
    }

    /**
     * 消息和响应码定制异常
     * @param code 响应码
     * @param message 异常消息
     */
    public ServiceException(String message, int code) {
        this.code = code;
        this.message = message;
    }
}
