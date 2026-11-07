package com.xiaoyang.adminapi.appuser.domain.dto;

import lombok.Data;

@Data
public class UserEditReqDTO {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 昵称
     */
    private String nickName;

    /**
     * 头像
     */
    private String avatar;
}
