package com.xiaoyang.portalservice.flash.service;

import com.xiaoyang.portalservice.flash.domain.dto.request.AppEditReqDTO;
import com.xiaoyang.portalservice.flash.domain.dto.GenerateAppResDTO;

public interface IAppGenerationService {
    GenerateAppResDTO generateApp(Long appId, String appDoc);

    GenerateAppResDTO appEdit(AppEditReqDTO appEditReqDTO);

    String vsCodeEdit(Long appId);

    Boolean completeEdit(Long appId);
}
