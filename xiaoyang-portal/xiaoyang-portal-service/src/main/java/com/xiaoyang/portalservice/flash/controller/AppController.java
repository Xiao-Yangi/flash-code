package com.xiaoyang.portalservice.flash.controller;

import com.xiaoyang.commoncore.domain.dto.BasePageDTO;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;
import com.xiaoyang.portalservice.flash.domain.dto.*;
import com.xiaoyang.portalservice.flash.domain.enums.AppListType;
import com.xiaoyang.portalservice.flash.domain.vo.ChatHistoryVO;
import com.xiaoyang.portalservice.flash.domain.vo.AppDetailVO;
import com.xiaoyang.portalservice.flash.domain.vo.AppVO;
import com.xiaoyang.portalservice.flash.service.IAppBasesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.repository.query.Param;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/app")
public class AppController {

    @Autowired
    private IAppBasesService appBasesService;

    /**
     * 案例中心
     * @param appListReqDTO
     * @return
     */
    @GetMapping("/list")
    public R<BasePageVO<AppVO>> list(AppListReqDTO appListReqDTO) {
        appListReqDTO.setListType(AppListType.DEPOLOY.getValue());
        BasePageDTO<AppDTO> appDTOBasePageDTO = appBasesService.list(appListReqDTO);
        BasePageVO<AppVO> appVOBasePageVO = new BasePageVO<>();
        BeanCopyUtil.copyProperties(appDTOBasePageDTO, appVOBasePageVO);
        return R.ok(appVOBasePageVO);
    }

    /**
     * 应用列表
     * @param appListReqDTO
     * @return
     */
    @GetMapping("/my/list")
    public R<BasePageVO<AppVO>> myList(AppListReqDTO appListReqDTO) {
        appListReqDTO.setListType(AppListType.MY.getValue());
        BasePageDTO<AppDTO> appDTOBasePageDTO = appBasesService.list(appListReqDTO);
        BasePageVO<AppVO> appVOBasePageVO = new BasePageVO<>();
        BeanCopyUtil.copyProperties(appDTOBasePageDTO, appVOBasePageVO);
        return R.ok(appVOBasePageVO);
    }

    /**
     * 应用详情
     * @param appId
     * @return
     */
    @GetMapping("/detail")
    public R<AppDetailVO> detail(@Param("appId") Long appId) {
        AppDetailDTO appDetailDTO = appBasesService.detail(appId);
        AppDetailVO appDetailVO = new AppDetailVO();
        BeanCopyUtil.copyProperties(appDetailDTO, appDetailVO);
        return R.ok(appDetailVO);
    }

    /**
     * 应用聊天历史列表
     * @param chatHistoryListReqDTO
     * @return
     */
    @GetMapping("/chat/history/list")
    public R<BasePageVO<ChatHistoryVO>> chatHistoryList(@RequestBody ChatHistoryListReqDTO chatHistoryListReqDTO) {
        BasePageDTO<ChatHistoryDTO> appChatHistoryDTOBasePageDTO = appBasesService.chatHistoryList(chatHistoryListReqDTO);
        BasePageVO<ChatHistoryVO> appChatHistoryVOBasePageVO = new BasePageVO<>();
        BeanCopyUtil.copyProperties(appChatHistoryDTOBasePageDTO, appChatHistoryVOBasePageVO);
        return R.ok(appChatHistoryVOBasePageVO);
    }
}
