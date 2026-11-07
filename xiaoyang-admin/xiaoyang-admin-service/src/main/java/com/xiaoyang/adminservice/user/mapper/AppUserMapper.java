package com.xiaoyang.adminservice.user.mapper;

import com.xiaoyang.adminapi.appuser.domain.dto.AppUserListReqDTO;
import com.xiaoyang.adminservice.user.domain.entity.AppUser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 应用端人员表 Mapper 接口
 * @author xiaoyang
 * @since 2026-08-28
 */
@Mapper
public interface AppUserMapper extends BaseMapper<AppUser> {

    /**
     * 根据条件查询总条数
     * @param reqDTO
     * @return
     */
    Long selectTotals(AppUserListReqDTO reqDTO);

    /**
     * 根据条件查询分页列表
     * @param reqDTO
     * @return
     */
    List<AppUser> selectPage(AppUserListReqDTO reqDTO);
}
