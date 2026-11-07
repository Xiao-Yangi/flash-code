package com.xiaoyang.commonsecurity.domain.dto;

import lombok.Data;

@Data
public class TokenDTO {

    /**
     * 访问令牌
     */
    private String accessToken;

    /**
     * 过期时间
     */
    private Long expires;
}
