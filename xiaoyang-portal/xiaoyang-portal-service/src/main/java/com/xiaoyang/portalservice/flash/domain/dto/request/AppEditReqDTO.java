package com.xiaoyang.portalservice.flash.domain.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppEditReqDTO {

    @NotNull(message = "appId不能为空")
    private Long appId;

    private String elementSelector;

    private String newContent;
}
