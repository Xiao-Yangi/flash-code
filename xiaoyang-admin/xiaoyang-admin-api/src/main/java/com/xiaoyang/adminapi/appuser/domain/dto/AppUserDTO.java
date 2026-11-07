package com.xiaoyang.adminapi.appuser.domain.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class AppUserDTO implements Serializable {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 昵称
     */
    private String nickName;

    /**
     * 电话
     */
    private String phoneNumber;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 微信openId
     */
    private String openId;

    /**
     * 头像
     */
    private String avatar;
}
