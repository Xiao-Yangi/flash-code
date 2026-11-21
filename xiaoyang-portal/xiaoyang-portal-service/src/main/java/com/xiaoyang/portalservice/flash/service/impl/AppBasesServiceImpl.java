package com.xiaoyang.portalservice.flash.service.impl;

import com.xiaoyang.adminapi.appuser.domain.dto.AppUserDTO;
import com.xiaoyang.commoncore.domain.dto.BasePageDTO;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commoncore.utils.JsonUtil;
import com.xiaoyang.commoncore.utils.StringUtil;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.exception.ServiceException;
import com.xiaoyang.commonredis.service.RedisService;
import com.xiaoyang.portalservice.flash.constants.AppConstants;
import com.xiaoyang.portalservice.flash.domain.dto.*;
import com.xiaoyang.portalservice.flash.domain.dto.request.AppListReqDTO;
import com.xiaoyang.portalservice.flash.domain.dto.request.ChatHistoryListReqDTO;
import com.xiaoyang.portalservice.flash.domain.entity.App;
import com.xiaoyang.portalservice.flash.domain.enums.AppListType;
import com.xiaoyang.portalservice.flash.domain.enums.DeployStatus;
import com.xiaoyang.portalservice.flash.mapper.AppMapper;
import com.xiaoyang.portalservice.flash.mapper.ChatHistoryMapper;
import com.xiaoyang.portalservice.flash.service.IAppBasesService;
import com.xiaoyang.portalservice.user.service.IUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class AppBasesServiceImpl implements IAppBasesService {

    @Autowired
    private IUserService userService;

    @Autowired
    private RedisService redisService;

    @Autowired
    private AppMapper appMapper;

    @Autowired
    private ChatHistoryMapper chatHistoryMapper;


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
            log.info("查询已部署应用列表：{}", appListReqDTO);
            appListReqDTO.setDeployStatus(DeployStatus.DEPLOYED.getValue());
        } else if (listType == AppListType.MY.getValue()) {
            // 查询个人的应用列表
            log.info("查询个人应用列表：{}", appListReqDTO);
            Long userId = userService.getLoginUser().getUserId();
            appListReqDTO.setUserId(userId);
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

    /**
     * 查询应用详情
     * @param appId
     * @return
     */
    @Override
    public AppDetailDTO detail(Long appId) {
        if (null == appId) {
            log.error("app id 为空", appId);
            throw new ServiceException("app id 为空", ResultCode.INVALID_PARA.getCode());
        }
        log.info("查询应用详情：{}", appId);

        // 1. 查询缓存
        AppDetailDTO appDetailDTO = redisService.getCacheObject(AppConstants.APP_DETAIL_CACHE_KEY + appId, AppDetailDTO.class);
        if (null == appDetailDTO) {
            log.info("缓存中不存在应用详情，从数据库中查询：{}", appId);
            // 2. 查询数据库
            App app = appMapper.selectById(appId);
            if (null == app) {
                log.error("应用不存在：{}", appId);
                throw new ServiceException("应用不存在", ResultCode.INVALID_PARA.getCode());
            }
            appDetailDTO = new AppDetailDTO();
            BeanCopyUtil.copyProperties(app, appDetailDTO);
            appDetailDTO.setId(appId);
            if (StringUtils.hasText(appDetailDTO.getPreviewUrl())) {
                redisService.setCacheObject(AppConstants.APP_DETAIL_CACHE_KEY + appId, appDetailDTO,
                        AppConstants.APP_DETAIL_CACHE_TTL_SECONDS, TimeUnit.SECONDS);
                log.info("缓存应用{}详情：{}", appId, JsonUtil.obj2String(appDetailDTO));
            }
        }
        // 3.校验
        checkPermission(appDetailDTO.getUserId(), appDetailDTO.getDeployStatus());

        return appDetailDTO;
    }

    /**
     * 查询应用聊天历史列表
     * @param chatHistoryListReqDTO
     * @return
     */
    @Override
    public BasePageDTO<ChatHistoryDTO> chatHistoryList(ChatHistoryListReqDTO chatHistoryListReqDTO) {
        App app = appMapper.selectById(chatHistoryListReqDTO.getAppId());
        if (null == app) {
            log.error("应用不存在：{}", chatHistoryListReqDTO.getAppId());
            throw new ServiceException("应用不存在", ResultCode.INVALID_PARA.getCode());
        }
        checkPermission(app.getUserId(), app.getDeployStatus());

        Integer totals = chatHistoryMapper.selectChatHistoryCount(chatHistoryListReqDTO);
        log.info("查询应用聊天历史列表总条数：{}", totals);
        BasePageDTO<ChatHistoryDTO> result = new BasePageDTO();
        if (totals == 0) {
            result.setTotals(0);
            result.setTotalPages(0);
            result.setList(new ArrayList<>());
            return result;
        }
        List<ChatHistoryDTO> historyDTOList = chatHistoryMapper.selectChatHistoryPage(chatHistoryListReqDTO);
        result.setTotals(totals);
        result.setTotalPages(BasePageDTO.calculateTotalPages(totals, chatHistoryListReqDTO.getPageSize()));
        if (CollectionUtils.isEmpty(historyDTOList)) {
            result.setList(new ArrayList<>());
            return result;
        }
        result.setList(historyDTOList);
        return result;
    }

    private void checkPermission(Long userId, Integer deployStatus) {
        Long loginUserId = userService.getLoginUser().getUserId();
        boolean hasPermission = false;
        if (loginUserId != null && loginUserId.equals(userId)) {
            // 当前用户自己创建的应用，无论是否发布都可以查看
            hasPermission = true;
        } else {
            // 非当前用户创建的应用，仅处于部署状态的应用可以查看
            if (deployStatus != null && deployStatus == DeployStatus.DEPLOYED.getValue()) {
                hasPermission = true;
            }
        }

        if (!hasPermission) {
            throw new ServiceException("无权查看该应用的详情");
        }
    }
}
