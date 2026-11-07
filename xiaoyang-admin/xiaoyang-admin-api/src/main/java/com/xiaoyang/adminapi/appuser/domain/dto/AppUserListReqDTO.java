package com.xiaoyang.adminapi.appuser.domain.dto;

import com.xiaoyang.commondomain.domain.dto.BasePageReqDTO;
import lombok.Data;

import java.io.Serializable;

@Data
public class AppUserListReqDTO extends BasePageReqDTO implements Serializable {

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
}
