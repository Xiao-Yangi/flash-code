package com.xiaoyang.portalservice.flash.domain.dto;

import lombok.Data;

@Data
public class RequirementsDTO {
    /**
     * 应用id
     */
    private Long appId;

    /**
     * 需求文档内容
     */
    private String content;
}
