package com.xiaoyang.portalservice.flash.domain.dto;

import lombok.Data;

@Data
public class ChatHistoryDTO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 消息角色：0=用户，1=AI助手
     */
    private Integer msgRole;

    /**
     * 消息内容
     */
    private String content;
}
