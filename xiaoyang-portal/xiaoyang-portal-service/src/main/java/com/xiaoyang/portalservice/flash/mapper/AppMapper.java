package com.xiaoyang.portalservice.flash.mapper;

import com.xiaoyang.portalservice.flash.domain.entity.App;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 应用信息表 Mapper 接口
 * @author xiaoyang
 * @since 2026-11-07
 */
@Mapper
public interface AppMapper extends BaseMapper<App> {

}
