package com.xiaoyang.adminservice.config.service;

import com.xiaoyang.adminapi.config.domain.dto.ArgumentAddReqDTO;
import com.xiaoyang.adminapi.config.domain.dto.ArgumentDTO;
import com.xiaoyang.adminapi.config.domain.dto.ArgumentEditReqDTO;
import com.xiaoyang.adminapi.config.domain.dto.ArgumentListReqDTO;
import com.xiaoyang.adminapi.config.domain.vo.ArgumentVO;
import com.xiaoyang.adminservice.config.domain.entity.SysArgument;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;

import java.util.List;

/**
 * 系统参数表 服务类
 * @author xiaoyang
 * @since 2026-08-24
 */
public interface ISysArgumentService {

    /**
     * 添加参数
     * @param argumentAddReqDTO
     * @return
     */
    Long add(ArgumentAddReqDTO argumentAddReqDTO);

    /**
     * 获取参数列表
     * @param argumentListReqDTO
     * @return
     */
    BasePageVO<ArgumentVO> list(ArgumentListReqDTO argumentListReqDTO);

    /**
     * 编辑参数
     * @param argumentEditReqDTO
     * @return
     */
    Long edit(ArgumentEditReqDTO argumentEditReqDTO);

    /**
     * 根据键名获取参数
     * @param configKey
     * @return
     */
    ArgumentDTO getByConfigKey(String configKey);

    /**
     * 根据键名列表获取参数列表
     * @param configKeys
     * @return
     */
    List<ArgumentDTO> getByConfigKeys(List<String> configKeys);
}
