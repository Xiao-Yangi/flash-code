package com.xiaoyang.portalservice.flash.controller;

import com.xiaoyang.commoncore.domain.dto.BasePageDTO;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;
import com.xiaoyang.portalservice.flash.domain.dto.AppDTO;
import com.xiaoyang.portalservice.flash.domain.dto.AppListReqDTO;
import com.xiaoyang.portalservice.flash.domain.enums.AppListType;
import com.xiaoyang.portalservice.flash.domain.vo.AppVO;
import com.xiaoyang.portalservice.flash.service.IAppBasesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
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
}
