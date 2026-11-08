package com.xiaoyang.portalservice.flash.service;

import com.xiaoyang.portalservice.flash.domain.dto.GenerateAppResDTO;

public interface IAppGenerationService {
    GenerateAppResDTO generateApp(Long appId, String appDoc);
}
