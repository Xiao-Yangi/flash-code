package com.xiaoyang.portalservice.flash.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum DeployStatus {

    NOT_DEPLOYED(0, "未部署"),

    DEPLOYED(1, "已部署");

    private Integer value;

    private String desc;
}