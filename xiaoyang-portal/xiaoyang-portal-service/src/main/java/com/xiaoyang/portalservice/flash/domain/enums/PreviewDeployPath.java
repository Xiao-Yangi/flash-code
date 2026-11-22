package com.xiaoyang.portalservice.flash.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum PreviewDeployPath {

    PREVIEW("user-preview", "预览地址"),

    DEPLOY("user-deploy", "部署地址");

    private String path;

    private String desc;
}