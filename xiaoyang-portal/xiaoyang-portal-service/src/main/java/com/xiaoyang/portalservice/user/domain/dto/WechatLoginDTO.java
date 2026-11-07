package com.xiaoyang.portalservice.user.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class WechatLoginDTO extends LoginDTO {

    /**
     * 微信openID
     */
    @NotBlank(message = "openID不能为空！")
    private String openId;
}
