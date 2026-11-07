package com.xiaoyang.adminservice.config.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiaoyang.adminapi.config.domain.dto.ArgumentAddReqDTO;
import com.xiaoyang.adminapi.config.domain.dto.ArgumentDTO;
import com.xiaoyang.adminapi.config.domain.dto.ArgumentEditReqDTO;
import com.xiaoyang.adminapi.config.domain.dto.ArgumentListReqDTO;
import com.xiaoyang.adminapi.config.domain.vo.ArgumentVO;
import com.xiaoyang.adminservice.config.domain.entity.SysArgument;
import com.xiaoyang.adminservice.config.mapper.SysArgumentMapper;
import com.xiaoyang.adminservice.config.service.ISysArgumentService;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;
import com.xiaoyang.commondomain.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 系统参数表 服务实现类
 * @author xiaoyang
 * @since 2026-08-24
 */
@Slf4j
@Service
public class SysArgumentServiceImpl implements ISysArgumentService {

    @Autowired
    private SysArgumentMapper sysArgumentMapper;

    /**
     * 添加参数
     * @param argumentAddReqDTO
     * @return
     */
    @Override
    public Long add(ArgumentAddReqDTO argumentAddReqDTO) {
        SysArgument sysArgument = sysArgumentMapper.selectOne(new LambdaQueryWrapper<SysArgument>()
                .eq(SysArgument::getConfigKey, argumentAddReqDTO.getConfigKey())
                .or()
                .eq(SysArgument::getName, argumentAddReqDTO.getName()));
        if (sysArgument != null) {
            // 参数已存在
            throw new ServiceException("参数已存在", ResultCode.ERROR.getCode());
        }

        sysArgument = new SysArgument();
        BeanCopyUtil.copyProperties(argumentAddReqDTO, sysArgument);
        log.info("sysArgument：{}", sysArgument);
        sysArgumentMapper.insert(sysArgument);

        return sysArgument.getId();
    }

    /**
     * 获取参数列表
     * @param argumentListReqDTO
     * @return
     */
    @Override
    public BasePageVO<ArgumentVO> list(ArgumentListReqDTO argumentListReqDTO) {
        BasePageVO<ArgumentVO> result = new BasePageVO<>();

        LambdaQueryWrapper<SysArgument> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (StringUtils.isNotBlank(argumentListReqDTO.getConfigKey())) {
            lambdaQueryWrapper.eq(SysArgument::getConfigKey, argumentListReqDTO.getConfigKey());
        }
        if (StringUtils.isNotBlank(argumentListReqDTO.getName())) {
            lambdaQueryWrapper.like(SysArgument::getName, argumentListReqDTO.getName());
        }
        Page<SysArgument> page = sysArgumentMapper.selectPage(new Page<>(argumentListReqDTO.getPageNo().longValue(),
                argumentListReqDTO.getPageSize().longValue()), lambdaQueryWrapper);

        result.setTotals((int) page.getTotal());
        result.setTotalPages((int) page.getPages());
        result.setList(BeanCopyUtil.copyListProperties(page.getRecords(), ArgumentVO::new));

        return result;
    }

    /**
     * 编辑参数
     * @param argumentEditReqDTO
     * @return
     */
    @Override
    public Long edit(ArgumentEditReqDTO argumentEditReqDTO) {
        SysArgument sysArgument = sysArgumentMapper.selectOne(new LambdaQueryWrapper<SysArgument>()
                .eq(SysArgument::getConfigKey, argumentEditReqDTO.getConfigKey())); // 根据参数键名查询
        if (sysArgument == null) {
            throw new ServiceException("参数不存在", ResultCode.ERROR.getCode());
        }

        if (sysArgumentMapper.selectOne(new LambdaQueryWrapper<SysArgument>()
                .eq(SysArgument::getName, argumentEditReqDTO.getName())
                .ne(SysArgument::getConfigKey, argumentEditReqDTO.getConfigKey())) != null) {
            throw new ServiceException("参数已冲突", ResultCode.ERROR.getCode());
        }

        BeanCopyUtil.copyProperties(argumentEditReqDTO, sysArgument);
        sysArgumentMapper.updateById(sysArgument);

        return sysArgument.getId();
    }

    /**
     * 根据参数键名获取参数
     * @param configKey
     * @return
     */
    @Override
    public ArgumentDTO getByConfigKey(String configKey) {
        ArgumentDTO argumentDTO = new ArgumentDTO();
        SysArgument sysArgument = sysArgumentMapper.selectOne(new LambdaQueryWrapper<SysArgument>()
                .eq(SysArgument::getConfigKey, configKey));
        if (sysArgument != null) {
            BeanCopyUtil.copyProperties(sysArgument, argumentDTO);
            return argumentDTO;
        }
        return null;
    }

    /**
     * 根据参数键名列表获取参数
     * @param configKeys
     * @return
     */
    @Override
    public List<ArgumentDTO> getByConfigKeys(List<String> configKeys) {
        List<ArgumentDTO> result = new ArrayList<>();
        List<SysArgument> sysArguments = sysArgumentMapper.selectList(new LambdaQueryWrapper<SysArgument>()
                .in(SysArgument::getConfigKey, configKeys));
//        if (!sysArguments.isEmpty()) {
//            result = BeanCopyUtil.copyListProperties(sysArguments, ArgumentDTO::new);
//            return result;
//        }
        result = BeanCopyUtil.copyListProperties(sysArguments, ArgumentDTO::new);
        return result;
    }
}
