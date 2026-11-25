package com.xiaoyang.portalservice.flash.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AppListType {

    DEPOLOY(0, "已部署"),

    MY(1, "我的应用");

    private int value;

    private String desc;
}
