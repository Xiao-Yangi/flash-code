package com.xiaoyang.commondomain.domain.vo;

import lombok.Data;

@Data
public class TokenVO {

    /**
     * jwt令牌
     */
    private String accessToken;

    /**
     * 过期时间
     */
    private Long expires;
}
