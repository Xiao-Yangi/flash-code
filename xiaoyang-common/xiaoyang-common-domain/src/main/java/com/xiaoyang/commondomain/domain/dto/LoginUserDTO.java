package com.xiaoyang.commondomain.domain.dto;

import lombok.Data;

@Data
public class LoginUserDTO {

    /**
     * 用户标识
     */
    private String token;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String userName;

    /**
     * 登录时间
     */
    private Long loginTime;

    /**
     * 过期时间
     */
    private Long expireTime;
}
