package com.xiaoyang.portalservice.flash.domain.dto;

import lombok.Data;

@Data
public class AppDetailDTO {
    /**
     * 主键id--appId
     */
    private Long id;

    /**
     * 所属用户主键ID
     */
    private Long userId;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 应用类型：0=html，1=vue3，2=vue3_spring
     */
    private Integer appType;

    /**
     * 预览的url
     */
    private String previewUrl;

    /**
     * 部署状态： 0=未部署  1=已部署
     */
    private Integer deployStatus;
}
