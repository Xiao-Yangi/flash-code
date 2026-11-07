package com.xiaoyang.portalservice.flash.service;

import com.xiaoyang.portalservice.flash.domain.dto.RequirementsDTO;

/**
 * <p>
 * 应用信息表 服务类
 * </p>
 *
 * @author xiaoyang
 * @since 2026-11-07
 */
public interface IRequirementsService {

    RequirementsDTO generateRequirements(String input);
}
