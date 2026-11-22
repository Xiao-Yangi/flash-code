package com.xiaoyang.portalservice.flash.service;

import com.xiaoyang.commoncore.domain.dto.BasePageDTO;
import com.xiaoyang.portalservice.flash.domain.dto.*;
import com.xiaoyang.portalservice.flash.domain.dto.request.AppListReqDTO;
import com.xiaoyang.portalservice.flash.domain.dto.request.ChatHistoryListReqDTO;

public interface IAppBasesService {
    BasePageDTO<AppDTO> list(AppListReqDTO appListReqDTO);

    AppDetailDTO detail(Long appId);

    BasePageDTO<ChatHistoryDTO> chatHistoryList(ChatHistoryListReqDTO chatHistoryListReqDTO);
}
