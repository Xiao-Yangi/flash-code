package com.xiaoyang.adminservice.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaoyang.adminapi.appuser.domain.dto.AppUserDTO;
import com.xiaoyang.adminapi.appuser.domain.dto.AppUserListReqDTO;
import com.xiaoyang.adminapi.appuser.domain.dto.UserEditReqDTO;
import com.xiaoyang.adminservice.user.config.RabbitConfig;
import com.xiaoyang.adminservice.user.domain.entity.AppUser;
import com.xiaoyang.adminservice.user.mapper.AppUserMapper;
import com.xiaoyang.adminservice.user.service.IAppUserService;
import com.xiaoyang.commoncore.domain.dto.BasePageDTO;
import com.xiaoyang.commoncore.utils.AESUtil;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.domain.dto.BasePageReqDTO;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;
import com.xiaoyang.commondomain.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * c端用户相关操作实现类
 * @author xiaoyang
 * @since 2026-08-28
 */
@Slf4j
@Component
@RefreshScope // 开启配置刷新
public class AppUserServiceImpl implements IAppUserService {

    @Value("${appuser.info.defaultAvatar}")
    private String defaultAvatar;

    @Autowired
    private AppUserMapper appUserMapper;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    /**
     * 根据openId注册用户
     * @param openId
     * @return
     */
    @Override
    public AppUserDTO registerByOpenId(String openId) {
        if (StringUtils.isEmpty(openId)) {
            throw new ServiceException("openId不能为空", ResultCode.INVALID_PARA.getCode());
        }
        log.info("根据openId注册用户：{}", openId);
        AppUser user = new AppUser();
        user.setOpenId(openId);
        user.setNickName("用户" + openId);
        user.setAvatar(defaultAvatar);
        appUserMapper.insert(user);

        log.info("注册用户成功：{}", user.getId());
        AppUserDTO userDTO = new AppUserDTO();
        BeanCopyUtil.copyProperties(user, userDTO);
        userDTO.setUserId(user.getId());
        return userDTO;
    }

    /**
     * 根据openId查询用户
     * @param openId
     * @return
     */
    @Override
    public AppUserDTO findByOpenId(String openId) {
        if (StringUtils.isEmpty(openId)) {
//            throw new ServiceException("openId不能为空", ResultCode.INVALID_PARA.getCode());
            log.info("openId不能为空：{}", openId);
            return null;
        }
        AppUser user = appUserMapper.selectOne(new LambdaQueryWrapper<AppUser>().eq(AppUser::getOpenId, openId));
        if (null == user) {
//            throw new ServiceException("用户不存在", ResultCode.USER_NOT_FOUND.getCode());
            log.info("用户不存在：{}", openId);
            return null;
        }
        AppUserDTO userDTO = new AppUserDTO();
        BeanCopyUtil.copyProperties(user, userDTO);
        userDTO.setUserId(user.getId());
        userDTO.setPhoneNumber(AESUtil.decryptStr(user.getPhoneNumber()));
        return userDTO;
    }

    /**
     * 编辑用户
     * @param userEditReqDTO
     */
    @Override
    public void edit(UserEditReqDTO userEditReqDTO) {
        AppUser appUser = appUserMapper.selectById(userEditReqDTO.getUserId());
        if (null == appUser) {
            throw new ServiceException("用户不存在", ResultCode.USER_NOT_FOUND.getCode());
        }
        // 修改的内容
        appUser.setNickName(userEditReqDTO.getNickName());
        appUser.setAvatar(userEditReqDTO.getAvatar());
        appUserMapper.updateById(appUser);
        log.info("编辑用户成功：{}", userEditReqDTO.getUserId());

        // 发送广播消息
        AppUserDTO userDTO = new AppUserDTO();
        BeanCopyUtil.copyProperties(appUser, userDTO);
        userDTO.setUserId(appUser.getId());
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE_NAME, "", userDTO);
            log.info("发送广播消息成功：{}", userDTO.getUserId());
        } catch (Exception e) {
            log.error("发送广播消息失败：{}", userDTO.getUserId(), e);
        }
    }

    /**
     * 查询用户列表
     * @param appUserListReqDTO
     * @return
     */
    @Override
    public BasePageVO<AppUserDTO> list(AppUserListReqDTO appUserListReqDTO) {
        AppUserListReqDTO reqDTO = new AppUserListReqDTO();
        BeanCopyUtil.copyProperties(appUserListReqDTO, reqDTO);
        reqDTO.setPhoneNumber(AESUtil.encryptHex(appUserListReqDTO.getPhoneNumber()));
        BasePageVO<AppUserDTO> result = new BasePageVO<>();

        Long totals = appUserMapper.selectTotals(reqDTO);
        if (totals == 0) {
            log.info("查询用户列表为空：{}", appUserListReqDTO);
            result.setTotals(0);
            result.setTotalPages(0);
            result.setList(new ArrayList<>());
            return result;
        }

        List<AppUser> appUserList = appUserMapper.selectPage(reqDTO);
        result.setTotals(totals.intValue());
        result.setTotalPages(BasePageDTO.calculateTotalPages(totals, appUserListReqDTO.getPageSize()));
        // 超页
        if (CollectionUtils.isEmpty(appUserList)) {
            log.info("超出查询⼈员列表范围，totals:{}, totalPages:{}, pageNo:{}, pageSize:{}",
                    result.getTotals(), result.getTotalPages(), reqDTO.getPageNo(), reqDTO.getPageSize());
            result.setList(Arrays.asList());
            return result;
        }

        result.setList(appUserList.stream()
                .map(appUser -> {
                    AppUserDTO userDTO = new AppUserDTO();
                    BeanCopyUtil.copyProperties(appUser, userDTO);
                    userDTO.setUserId(appUser.getId());
                    userDTO.setPhoneNumber(AESUtil.decryptStr(appUser.getPhoneNumber()));
                    return userDTO;
        }).collect(Collectors.toList()));

        return result;
    }

    /**
     * 根据id查询用户
     * @param userId
     * @return
     */
    @Override
    public AppUserDTO findById(Long userId) {
        if (null == userId) {
            log.info("userId不能为空：{}", userId);
            return null;
        }
        AppUser appUser = appUserMapper.selectById(userId);
        if (null == appUser) {
            log.info("用户不存在：{}", userId);
            return null;
        }
        AppUserDTO userDTO = new AppUserDTO();
        BeanCopyUtil.copyProperties(appUser, userDTO);
        userDTO.setUserId(appUser.getId());
        userDTO.setPhoneNumber(AESUtil.decryptStr(appUser.getPhoneNumber())); // 解密
        return userDTO;
    }

    /**
     * 根据id列表查询用户列表
     * @param userIds
     * @return
     */
    @Override
    public List<AppUserDTO> list(List<Long> userIds) {
        if (CollectionUtils.isEmpty(userIds)) {
            log.info("userIds不能为空：{}", userIds);
            return null;
        }
        List<AppUser> appUserList = appUserMapper.selectBatchIds(userIds);
        if (CollectionUtils.isEmpty(appUserList)) {
            log.info("用户列表为空：{}", userIds);
            return null;
        }
        return appUserList.stream()
                .map(appUser -> {
                    AppUserDTO userDTO = new AppUserDTO();
                    BeanCopyUtil.copyProperties(appUser, userDTO);
                    userDTO.setUserId(appUser.getId());
                    userDTO.setPhoneNumber(AESUtil.decryptStr(appUser.getPhoneNumber())); // 解密
                    return userDTO;
                }).collect(Collectors.toList());
    }

    /**
     * 根据邮箱注册用户
     * @param email
     * @return
     */
    @Override
    public AppUserDTO registerByEmail(String email) {
        if (StringUtils.isEmpty(email)) {
            throw new ServiceException("email不能为空", ResultCode.INVALID_PARA.getCode());
        }
        log.info("根据邮箱注册用户：{}", email);

        AppUser user = new AppUser();
        user.setEmail(email);
        user.setNickName("用户" + email);
        user.setAvatar(defaultAvatar);

        appUserMapper.insert(user);
        log.info("注册用户成功：{}", user.getId());
        AppUserDTO userDTO = new AppUserDTO();
        BeanCopyUtil.copyProperties(user, userDTO);
        userDTO.setUserId(user.getId());
        return userDTO;
    }

    /**
     * 根据邮箱查询用户
     * @param email
     * @return
     */
    @Override
    public AppUserDTO findByEmail(String email) {
        if (StringUtils.isEmpty(email)) {
            log.info("email不能为空：{}", email);
            return null;
        }
        AppUser appUser = appUserMapper.selectOne(new LambdaQueryWrapper<AppUser>().eq(AppUser::getEmail, email));
        if (null == appUser) {
            log.info("用户不存在：{}", email);
            return null;
        }
        AppUserDTO appUserDTO = new AppUserDTO();
        BeanCopyUtil.copyProperties(appUser, appUserDTO);
        appUserDTO.setUserId(appUser.getId());

        return appUserDTO;
    }
}
