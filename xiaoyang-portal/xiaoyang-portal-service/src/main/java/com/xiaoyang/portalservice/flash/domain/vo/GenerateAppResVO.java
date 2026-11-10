package com.xiaoyang.portalservice.flash.domain.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class GenerateAppResVO {

    @JsonSerialize(using = ToStringSerializer.class) // 防止前端截取 Long转String
    private Long appId;

    // 预览地址
    private String previewUrl;

    private Integer appType;
}
