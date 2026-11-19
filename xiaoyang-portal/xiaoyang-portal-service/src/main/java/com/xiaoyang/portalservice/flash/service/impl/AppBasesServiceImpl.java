package com.xiaoyang.portalservice.flash.service.impl;

import com.xiaoyang.adminapi.appuser.domain.dto.AppUserDTO;
import com.xiaoyang.commoncore.domain.dto.BasePageDTO;
import com.xiaoyang.portalservice.flash.domain.dto.AppDTO;
import com.xiaoyang.portalservice.flash.domain.dto.AppListReqDTO;
import com.xiaoyang.portalservice.flash.domain.enums.AppListType;
import com.xiaoyang.portalservice.flash.domain.enums.DeployStatus;
import com.xiaoyang.portalservice.flash.mapper.AppMapper;
import com.xiaoyang.portalservice.flash.service.IAppBasesService;
import com.xiaoyang.portalservice.user.service.IUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class AppBasesServiceImpl implements IAppBasesService {

    @Autowired
    private IUserService userService;

    @Autowired
    private AppMapper appMapper;

    /**
     * 查询应用列表
     * @param appListReqDTO
     * @return
     */
    @Override
    public BasePageDTO<AppDTO> list(AppListReqDTO appListReqDTO) {
        int listType = appListReqDTO.getListType();
        if (listType == AppListType.DEPOLOY.getValue()) {
            // 查询已部署的应用
            appListReqDTO.setDeployStatus(DeployStatus.DEPLOYED.getValue());
        } else if (listType == AppListType.MY.getValue()) {
            // 查询个人的应用列表
//            Long userId = userService.getLoginUser().getUserId();
//            appListReqDTO.setUserId(userId);
            appListReqDTO.setUserId(1L);
        }
        BasePageDTO<AppDTO> result = new BasePageDTO<>();

        // 查询应用列表总条数
        Integer totals = appMapper.selectAppsCount(appListReqDTO);
        log.info("查询应用列表总条数：{}", totals);
        if (totals == 0) {
            log.info("查询应用列表为空：{}", appListReqDTO);
            result.setTotals(0);
            result.setTotalPages(0);
            result.setList(new ArrayList<>());
            return result;
        }
        List<AppDTO> appDTOList = appMapper.selectPage(appListReqDTO);
        // 超页
        if (CollectionUtils.isEmpty(appDTOList)) {
            log.info("超出查询应用列表范围，totals:{}, totalPages:{}, pageNo:{}, pageSize:{}",
                    result.getTotals(), result.getTotalPages(), appListReqDTO.getPageNo(), appListReqDTO.getPageSize());
            result.setList(Arrays.asList());
            return result;
        }

        List<Long> userIdList = appDTOList.stream().map(AppDTO::getUserId).distinct().toList();
        Map<Long, AppUserDTO> userDTOMap = userService.listAppUsers(userIdList);
        if (!userDTOMap.isEmpty()) {
            appDTOList.forEach(appDTO -> {
                appDTO.setUserName(userDTOMap.get(appDTO.getUserId()).getNickName());
            });
        }

        // 设置分页信息
        result.setTotals(totals); // 设置总条数
        result.setTotalPages(BasePageDTO.calculateTotalPages(totals, appListReqDTO.getPageSize())); // 设置总页数
        result.setList(appDTOList); // 设置应用列表

        return result;
    }
}
