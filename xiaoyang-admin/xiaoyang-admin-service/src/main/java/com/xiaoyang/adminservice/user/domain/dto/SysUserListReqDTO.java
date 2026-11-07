package com.xiaoyang.adminservice.user.domain.dto;

import lombok.Data;

@Data
public class SysUserListReqDTO {
    /**
     * 用户id
     */
    private Long userId;

    /**
     * 手机号
     */
    private String phoneNumber;

    /**
     * 状态
     */
    private String status;
}
