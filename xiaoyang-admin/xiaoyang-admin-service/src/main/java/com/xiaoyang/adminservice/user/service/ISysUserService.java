package com.xiaoyang.adminservice.user.service;

import com.xiaoyang.adminservice.user.domain.dto.PasswordLoginDTO;
import com.xiaoyang.adminservice.user.domain.dto.SysUserDTO;
import com.xiaoyang.adminservice.user.domain.dto.SysUserListReqDTO;
import com.xiaoyang.adminservice.user.domain.dto.SysUserLoginDTO;
import com.xiaoyang.commonsecurity.domain.dto.TokenDTO;

import java.util.List;

/**
 * 管理端人员表 服务类
 * @author xiaoyang
 * @since 2026-08-26
 */
public interface ISysUserService {

    /**
     * 管理员密码登录
     * @param loginDTO
     * @return
     */
    TokenDTO login(PasswordLoginDTO loginDTO);

    /**
     * 添加或编辑用户
     * @param sysUserDTO
     * @return
     */
    Long addOrEditUser(SysUserDTO sysUserDTO);

    /**
     * 获取用户列表
     * @param sysUserListReqDTO
     * @return
     */
    List<SysUserDTO> getUserList(SysUserListReqDTO sysUserListReqDTO);

    /**
     * 获取当前登录用户信息
     * @return
     */
    SysUserLoginDTO getLoginUser();
}
