package com.xiaoyang.portalservice.flash.domain.dto.request;

import lombok.Data;

@Data
public class AppEditReqDTO {

    private Long appId;

    private String elementSelector;

    private String newContent;
}
