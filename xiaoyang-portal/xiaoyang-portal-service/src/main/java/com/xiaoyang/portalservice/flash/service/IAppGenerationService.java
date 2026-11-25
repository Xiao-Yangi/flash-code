package com.xiaoyang.portalservice.flash.service;

import com.xiaoyang.portalservice.flash.domain.dto.request.AppEditReqDTO;
import com.xiaoyang.portalservice.flash.domain.dto.GenerateAppResDTO;
import jakarta.validation.constraints.NotNull;

public interface IAppGenerationService {
    GenerateAppResDTO generateApp(Long appId, String appDoc);

    GenerateAppResDTO appEdit(AppEditReqDTO appEditReqDTO);

    String vsCodeEdit(Long appId);

    Boolean completeEdit(Long appId);

    String deployApp(Long appId);
}
