package com.xiaoyang.adminservice.user.controller;

import com.xiaoyang.adminservice.user.domain.dto.PasswordLoginDTO;
import com.xiaoyang.adminservice.user.domain.dto.SysUserDTO;
import com.xiaoyang.adminservice.user.domain.dto.SysUserListReqDTO;
import com.xiaoyang.adminservice.user.domain.dto.SysUserLoginDTO;
import com.xiaoyang.adminservice.user.domain.vo.SysUserLoginVO;
import com.xiaoyang.adminservice.user.domain.vo.SysUserVO;
import com.xiaoyang.commondomain.domain.vo.TokenVO;
import com.xiaoyang.adminservice.user.service.ISysUserService;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.commonsecurity.domain.dto.TokenDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户服务相关接口
 * @author xiaoyang
 * @since 2026-08-26
 */
@Slf4j
@RestController
@RequestMapping("/sys_user")
public class SysUserController {

    @Autowired
    private ISysUserService sysUserService;

    /**
     * 管理员密码登录
     * @param loginDTO
     * @return
     */
    @PostMapping("/login")
    public R<TokenVO> login(@RequestBody @Validated PasswordLoginDTO loginDTO) {
        log.info("管理员密码登录请求参数: {}", loginDTO);
        TokenVO tokenVO = new TokenVO();
        TokenDTO tokenDTO = sysUserService.login(loginDTO);
        BeanCopyUtil.copyProperties(tokenDTO, tokenVO);

        return R.ok(tokenVO);
    }

    /**
     * 添加或编辑用户
     * 超级管理员操作
     * @param sysUserDTO
     * @return
     */
    @PostMapping("/add_enit")
    public R<Long> addOrEditUser(@RequestBody @Validated SysUserDTO sysUserDTO) {
        return R.ok(sysUserService.addOrEditUser(sysUserDTO));
    }

    /**
     * 获取用户列表
     * @param sysUserListReqDTO
     * @return
     */
    @PostMapping("/list")
    public R<List<SysUserVO>> getUserList(@RequestBody SysUserListReqDTO sysUserListReqDTO) {
        List<SysUserDTO> sysUserDTOList = sysUserService.getUserList(sysUserListReqDTO);
        List<SysUserVO> result = new ArrayList<>();
        for (SysUserDTO sysUserDTO : sysUserDTOList) {
            SysUserVO sysUserVO = new SysUserVO();
            BeanCopyUtil.copyProperties(sysUserDTO, sysUserVO);
            sysUserVO.setId(sysUserDTO.getUserId());
            result.add(sysUserVO);
        }
        return R.ok(result);
    }

    /**
     * 获取当前登录用户信息
     * @return
     */
    @GetMapping("/login_info/get")
    public R<SysUserLoginVO> getLoginUser() {
        SysUserLoginDTO sysUserLoginDTO = sysUserService.getLoginUser();
        SysUserLoginVO result = new SysUserLoginVO();
        BeanCopyUtil.copyProperties(sysUserLoginDTO, result);
        return R.ok(result);
    }
}
