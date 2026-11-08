package com.xiaoyang.portalservice.flash.domain.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class GenerateAppResVO {

    @JsonSerialize(using = ToStringSerializer.class) // 防止前端截取 Long转String
    private String appId;

    private Integer appType;
}
