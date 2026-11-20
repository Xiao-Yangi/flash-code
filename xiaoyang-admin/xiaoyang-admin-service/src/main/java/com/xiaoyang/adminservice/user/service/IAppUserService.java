package com.xiaoyang.adminservice.user.service;

import com.xiaoyang.adminapi.appuser.domain.dto.AppUserDTO;
import com.xiaoyang.adminapi.appuser.domain.dto.AppUserListReqDTO;
import com.xiaoyang.adminapi.appuser.domain.dto.UserEditReqDTO;
import com.xiaoyang.commoncore.domain.dto.BasePageDTO;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;

import java.util.List;

/**
 * c端用户相关接口
 * @author xiaoyang
 * @since 2026-08-28
 */
public interface IAppUserService {

    /**
     * 根据openId注册用户
     * @param openId
     * @return
     */
    AppUserDTO registerByOpenId(String openId);

    /**
     * 根据openId查询用户
     * @param openId
     * @return
     */
    AppUserDTO findByOpenId(String openId);

    /**
     * 根据邮箱号注册用户
     * @param email
     * @return
     */
    AppUserDTO registerByEmail(String email);

    /**
     * 根据邮箱查询用户
     * @param email
     * @return
     */
    AppUserDTO findByEmail(String email);

    /**
     * 编辑用户
     * @param userEditReqDTO
     */
    void edit(UserEditReqDTO userEditReqDTO);

    /**
     * 查询用户列表
     * @param appUserListReqDTO
     * @return
     */
    BasePageDTO<AppUserDTO> list(AppUserListReqDTO appUserListReqDTO);

    /**
     * 根据用户id查询用户
     * @param userId
     * @return
     */
    AppUserDTO findById(Long userId);

    /**
     * 根据用户ID列表查询用户列表
     * @param userIds
     * @return
     */
    List<AppUserDTO> list(List<Long> userIds);
}
