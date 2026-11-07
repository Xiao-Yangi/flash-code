package com.xiaoyang.adminservice.user.service.impl;

import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaoyang.adminservice.config.service.ISysDictionaryTypeService;
import com.xiaoyang.adminservice.user.domain.dto.PasswordLoginDTO;
import com.xiaoyang.adminservice.user.domain.dto.SysUserDTO;
import com.xiaoyang.adminservice.user.domain.dto.SysUserListReqDTO;
import com.xiaoyang.adminservice.user.domain.dto.SysUserLoginDTO;
import com.xiaoyang.adminservice.user.domain.entity.SysUser;
import com.xiaoyang.adminservice.user.mapper.SysUserMapper;
import com.xiaoyang.adminservice.user.service.ISysUserService;
import com.xiaoyang.commoncore.utils.AESUtil;
import com.xiaoyang.commoncore.utils.BCryptUtils;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.constants.CommonConstants;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.exception.ServiceException;
import com.xiaoyang.commonsecurity.domain.dto.LoginUserDTO;
import com.xiaoyang.commonsecurity.domain.dto.TokenDTO;
import com.xiaoyang.commonsecurity.service.TokenService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理端⼈员表 服务实现类
 * @author xiaoyang
 * @since 2026-08-26
 */
@Slf4j
@Service
public class SysUserServiceImpl implements ISysUserService {

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ISysDictionaryTypeService dictionaryTypeService;

    /**
     * 管理员密码登录
     * @param loginDTO
     * @return
     */
    @Override
    public TokenDTO login(PasswordLoginDTO loginDTO) {
        LoginUserDTO loginUserDTO = new LoginUserDTO();

        // 手机号直接在数据库中查询
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getPhoneNumber, AESUtil.encryptHex(loginDTO.getPhone())));
        if (user == null) {
            throw new ServiceException(ResultCode.USER_NOT_FOUND);
        }

        // 验证密码
        // 1. 前端传入加密后的密码
        String password = AESUtil.decryptStr(loginDTO.getPassword()); // 解密后的原始密码
        if (StringUtils.isEmpty(password)) {
            throw new ServiceException("密码解析错误");
        }
        // 2. 加密查询密码
//        if (!user.getPassword().equals(DigestUtil.sha256Hex(password))) {
//            // 密码错误
//            throw new ServiceException(ResultCode.PASSWORD_ERROR);
//        }

        if (!BCryptUtils.matchesPassword(password, user.getPassword())) {
            throw new ServiceException(ResultCode.PASSWORD_ERROR);
        }

        // 校验用户状态
        if (CommonConstants.USER_STATUS_DISABLE.equals(user.getStatus())) {
            throw new ServiceException(ResultCode.USER_DISABLE);
        }

        // 设置登录用户信息
        loginUserDTO.setUserId(user.getId());
        loginUserDTO.setUserName(user.getNickName());
        loginUserDTO.setUserFrom(CommonConstants.USER_FROM_SYS);

        return tokenService.createToken(loginUserDTO);
    }

    /**
     * 添加或编辑用户
     * @param sysUserDTO
     * @return
     */
    @Override
    public Long addOrEditUser(SysUserDTO sysUserDTO) {
        SysUser user = new SysUser();

        SysUser existUser = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getPhoneNumber,
                AESUtil.encryptHex(sysUserDTO.getPhoneNumber())));
        // 校验手机号是否存在
        if (null != existUser && !existUser.getPhoneNumber().equals(AESUtil.encryptHex(sysUserDTO.getPhoneNumber()))) {
            throw new ServiceException("手机号已存在", ResultCode.INVALID_PARA.getCode());
        }

        // id为空时执行新增操作
        if (null == sysUserDTO.getUserId()) {
            // 新增用户
            if (!sysUserDTO.checkPassword()) {
                throw new ServiceException("密码为空或者密码长度小于8位", ResultCode.INVALID_PARA.getCode());
            }

            // 校验身份是否合法
            if (StringUtils.isEmpty(sysUserDTO.getIdentity()) || null == dictionaryTypeService.selectDictDataByKey(sysUserDTO.getIdentity())) {
                throw new ServiceException("身份不存在", ResultCode.INVALID_PARA.getCode());
            }

            user.setPassword(BCryptUtils.encryptPassword(sysUserDTO.getPassword())); // 设置密码
            // user.setPassword(DigestUtil.sha256Hex(sysUserDTO.getPassword())); // 设置密码
            user.setPhoneNumber(AESUtil.encryptHex(sysUserDTO.getPhoneNumber())); // 设置手机号
            user.setIdentity(sysUserDTO.getIdentity()); // 设置身份
        }
        // 编辑用户
        user.setId(sysUserDTO.getUserId());
        user.setPhoneNumber(AESUtil.encryptHex(sysUserDTO.getPhoneNumber())); // 修改手机号
        user.setNickName(sysUserDTO.getNickName()); // 修改用户昵称
        user.setStatus(sysUserDTO.getStatus()); // 修改用户状态
        user.setRemark(sysUserDTO.getRemark()); // 修改用户备注
        sysUserMapper.insertOrUpdate(user); // 插入或更新用户

        // 踢人
        if (null != sysUserDTO.getUserId() && CommonConstants.USER_STATUS_DISABLE.equalsIgnoreCase(sysUserDTO.getStatus())) {
            tokenService.delUser(sysUserDTO.getUserId(), CommonConstants.USER_FROM_SYS);
        }

        return user.getId();
    }

    /**
     * 获取用户列表
     * @param sysUserListReqDTO
     * @return
     */
    @Override
    public List<SysUserDTO> getUserList(SysUserListReqDTO sysUserListReqDTO) {
        SysUser userEntity = new SysUser();
        userEntity.setId(sysUserListReqDTO.getUserId());
        userEntity.setPhoneNumber(AESUtil.encryptHex(sysUserListReqDTO.getPhoneNumber()));
        userEntity.setStatus(sysUserListReqDTO.getStatus());

        List<SysUser> list = sysUserMapper.selectUserList(userEntity);
        List<SysUserDTO> sysUserDTOList = new ArrayList<>();

        for (SysUser user : list) {
            SysUserDTO sysUserDTO = new SysUserDTO();
            BeanCopyUtil.copyProperties(user, sysUserDTO);
            sysUserDTO.setUserId(user.getId());
            sysUserDTO.setPhoneNumber(AESUtil.decryptStr(user.getPhoneNumber()));
            sysUserDTOList.add(sysUserDTO);
        }
        return sysUserDTOList;
    }

    /**
     * 获取当前登录用户
     * @return
     */
    @Override
    public SysUserLoginDTO getLoginUser() {
        LoginUserDTO loginUser = tokenService.getLoginUser();
        if (null == loginUser && loginUser.getUserId() == null) {
            throw new ServiceException("用户token有误！", ResultCode.INVALID_PARA.getCode());
        }

        SysUser user = sysUserMapper.selectById(loginUser.getUserId());
        if (null == user) {
            throw new ServiceException("用户不存在！", ResultCode.INVALID_PARA.getCode());
        }

        SysUserLoginDTO sysUserLoginDTO = new SysUserLoginDTO();
        BeanCopyUtil.copyProperties(loginUser, sysUserLoginDTO);
        BeanCopyUtil.copyProperties(user, sysUserLoginDTO);

        return sysUserLoginDTO;
    }
}
