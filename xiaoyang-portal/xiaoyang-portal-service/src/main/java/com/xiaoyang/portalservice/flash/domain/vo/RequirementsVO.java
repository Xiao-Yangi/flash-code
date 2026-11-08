package com.xiaoyang.portalservice.flash.domain.vo;

import lombok.Data;

@Data
public class RequirementsVO {
    /**
     * 应用id
     */
    private Long appId;

    /**
     * 需求文档内容
     */
    private String content;
}
