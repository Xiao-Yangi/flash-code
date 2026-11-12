package com.xiaoyang.portalservice.flash.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ChatMsgRole {
    USER_ROLE("用户会话", 0),
    AI_ROLE("大模型会话", 1),

    ;

    private String role;

    private int value;
}
