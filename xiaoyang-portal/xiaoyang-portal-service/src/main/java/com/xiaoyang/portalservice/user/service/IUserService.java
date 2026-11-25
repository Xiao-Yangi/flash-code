package com.xiaoyang.portalservice.user.service;

import com.xiaoyang.adminapi.appuser.domain.dto.AppUserDTO;
import com.xiaoyang.adminapi.appuser.domain.dto.UserEditReqDTO;
import com.xiaoyang.commonsecurity.domain.dto.TokenDTO;
import com.xiaoyang.portalservice.user.domain.dto.AppUserLoginDTO;
import com.xiaoyang.portalservice.user.domain.dto.LoginDTO;

import java.util.List;
import java.util.Map;

public interface IUserService {

    /**
     * 微信登录
     * @param loginDTO
     * @return
     */
    TokenDTO login(LoginDTO loginDTO);

    /**
     * 发送验证码
     * @param email
     * @return
     */
    String sendCode(String email);

    /**
     * 编辑用户
     * @param userEditReqDTO
     */
    void edit(UserEditReqDTO userEditReqDTO);

    /**
     * 获取当前登录用户信息
     * @return
     */
    AppUserLoginDTO getLoginUser();

    /**
     * 用户退出登录
     * @return
     */
    void logout();

    Map<Long, AppUserDTO> listAppUsers(List<Long> userIdList);
}
