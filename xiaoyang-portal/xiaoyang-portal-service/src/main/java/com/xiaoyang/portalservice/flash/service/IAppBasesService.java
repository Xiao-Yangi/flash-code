package com.xiaoyang.portalservice.flash.service;

import com.xiaoyang.commoncore.domain.dto.BasePageDTO;
import com.xiaoyang.portalservice.flash.domain.dto.AppDTO;
import com.xiaoyang.portalservice.flash.domain.dto.AppListReqDTO;

public interface IAppBasesService {
    BasePageDTO<AppDTO> list(AppListReqDTO appListReqDTO);
}
