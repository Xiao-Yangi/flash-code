package com.xiaoyang.portalservice.flash.domain.dto.request;

import com.xiaoyang.commondomain.domain.dto.BasePageReqDTO;
import lombok.Data;

import java.io.Serializable;

@Data
public class AppListReqDTO extends BasePageReqDTO implements Serializable {

    // 应用类型
    private Integer appType;

    // 部署状态
    private Integer deployStatus;

    private Long userId;

    private Integer listType;
}
