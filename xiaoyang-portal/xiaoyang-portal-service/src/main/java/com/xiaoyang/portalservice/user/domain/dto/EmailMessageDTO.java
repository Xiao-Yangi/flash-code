package com.xiaoyang.portalservice.user.domain.dto;

import lombok.Data;

@Data
public class EmailMessageDTO {

    /**
     * 收件人邮箱
     */
    private String email;

    /**
     * 验证码
     */
    private String code;
}
