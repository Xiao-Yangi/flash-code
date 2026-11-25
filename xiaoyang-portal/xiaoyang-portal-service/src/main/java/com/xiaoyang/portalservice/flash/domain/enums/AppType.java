package com.xiaoyang.portalservice.flash.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AppType {

    HTML("HTML", 0),

    VUE3("VUE", 1),

    VUE3_SPRING("VUE_SPRING", 2);

    private String type;

    private int value;
}
