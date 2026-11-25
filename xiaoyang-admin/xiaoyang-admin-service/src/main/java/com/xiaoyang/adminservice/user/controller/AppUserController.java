package com.xiaoyang.adminservice.user.controller;

import com.xiaoyang.adminapi.appuser.domain.dto.AppUserDTO;
import com.xiaoyang.adminapi.appuser.domain.dto.AppUserListReqDTO;
import com.xiaoyang.adminapi.appuser.domain.dto.UserEditReqDTO;
import com.xiaoyang.adminapi.appuser.domain.vo.AppUserVO;
import com.xiaoyang.adminapi.appuser.feign.AppUserFeignClient;
import com.xiaoyang.adminservice.user.service.IAppUserService;
import com.xiaoyang.commoncore.domain.dto.BasePageDTO;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 远程调用--C端用户相关接口
 * @author xiaoyang
 * @since 2026-08-28
 */
@RestController
@RequestMapping("/app_user")
public class AppUserController implements AppUserFeignClient {

    @Autowired
    private IAppUserService appUserService;

    /**
     * 根据openId注册用户
     * @param openId
     * @return
     */
    @Override
    public R<AppUserVO> registerByOpenId(String openId) {
        AppUserVO result = new AppUserVO();
        AppUserDTO appUserDTO = appUserService.registerByOpenId(openId);
        BeanCopyUtil.copyProperties(appUserDTO, result);
        return R.ok(result);
    }

    /**
     * 根据邮箱号注册用户
     * @param email
     * @return
     */
    @Override
    public R<AppUserVO> registerByEmail(String email) {
        AppUserVO result = new AppUserVO();
        AppUserDTO appUserDTO = appUserService.registerByEmail(email);
        BeanCopyUtil.copyProperties(appUserDTO, result);
        return R.ok(result);
    }

    /**
     * 根据openId查询用户
     * @param openId
     * @return
     */
    @Override
    public R<AppUserVO> findByOpenId(String openId) {
        AppUserVO result = new AppUserVO();
        AppUserDTO appUserDTO = appUserService.findByOpenId(openId);
        if (appUserDTO == null) return null;

        BeanCopyUtil.copyProperties(appUserDTO, result);
        return R.ok(result);
    }

    /**
     * 根据邮箱查询用户
     * @param email
     * @return
     */
    @Override
    public R<AppUserVO> findByEmail(String email) {
        AppUserVO result = new AppUserVO();
        AppUserDTO appUserDTO = appUserService.findByEmail(email);
        if (appUserDTO == null) return null;

        BeanCopyUtil.copyProperties(appUserDTO, result);
        return R.ok(result);
    }

    /**
     * 编辑用户
     * @param userEditReqDTO
     * @return
     */
    @Override
    public R<Void> edit(UserEditReqDTO userEditReqDTO) {
        appUserService.edit(userEditReqDTO);
        return R.ok();
    }

    /**
     * 根据用户ID查询用户
     * @param userId
     * @return
     */
    @Override
    public R<AppUserVO> findById(Long userId) {
        AppUserDTO appUserDTO = appUserService.findById(userId);
        if (null == appUserDTO) {
            return R.fail("用户不存在");
        }
        AppUserVO result = new AppUserVO();
        BeanCopyUtil.copyProperties(appUserDTO, result);

        return R.ok(result);
    }

    /**
     * 根据用户ID列表查询用户列表
     * @param userIds
     * @return
     */
    @Override
    public R<List<AppUserVO>> list(List<Long> userIds) {
        List<AppUserDTO> appUserDTOS = appUserService.list(userIds);
        List<AppUserVO> result = BeanCopyUtil.copyListProperties(appUserDTOS, AppUserVO::new);
        return R.ok(result);
    }

    /**
     * 查询用户列表
     * @param appUserListReqDTO
     * @return
     */
    @GetMapping("/list/search")
    public R<BasePageVO<AppUserVO>> list(AppUserListReqDTO appUserListReqDTO) {
        BasePageVO<AppUserVO> result = new BasePageVO<>();
        BasePageDTO<AppUserDTO> appUserDTOBasePageVO = appUserService.list(appUserListReqDTO);
        BeanCopyUtil.copyProperties(appUserDTOBasePageVO, result);
        return R.ok(result);
    }
}
