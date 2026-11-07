package com.xiaoyang.commoncore.enums;

import lombok.Getter;

@Getter
public enum RejectType {
    AbortPolicy(1),

    CallerRunsPolicy(2),

    DiscardOldestPolicy(3),

    DiscardPolicy(4)
    ;

    private Integer value;

    RejectType(Integer value) {
        this.value = value;
    }
}
