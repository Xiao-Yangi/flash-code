package com.xiaoyang.adminservice.user.mapper;

import com.xiaoyang.adminservice.user.domain.entity.SysUser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 管理端⼈员表 Mapper 接口
 * @author xiaoyang
 * @since 2026-08-26
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    List<SysUser> selectUserList(SysUser user);
}
