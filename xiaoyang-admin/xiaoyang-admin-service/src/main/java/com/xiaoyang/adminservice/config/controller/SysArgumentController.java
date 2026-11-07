package com.xiaoyang.adminservice.config.controller;

import com.xiaoyang.adminapi.config.domain.dto.ArgumentAddReqDTO;
import com.xiaoyang.adminapi.config.domain.dto.ArgumentDTO;
import com.xiaoyang.adminapi.config.domain.dto.ArgumentEditReqDTO;
import com.xiaoyang.adminapi.config.domain.dto.ArgumentListReqDTO;
import com.xiaoyang.adminapi.config.domain.vo.ArgumentVO;
import com.xiaoyang.adminapi.config.feign.ArgumentFeignClient;
import com.xiaoyang.adminservice.config.service.ISysArgumentService;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 系统参数相关接口
 * @author xiaoyang
 * @since 2026-08-24
 */
@Slf4j
@RestController
@RequestMapping("/argument")
public class SysArgumentController implements ArgumentFeignClient {

    @Autowired
    private ISysArgumentService sysArgumentService;

    /**
     * 添加参数
     * @param argumentAddReqDTO
     * @return
     */
    @PostMapping("/add")
    public R<Long> add(@RequestBody ArgumentAddReqDTO argumentAddReqDTO) {
        log.info("请求参数{}", argumentAddReqDTO);
        return R.ok(sysArgumentService.add(argumentAddReqDTO));
    }

    /**
     * 获取参数列表
     * @param argumentListReqDTO
     * @return
     */
    @GetMapping("/list")
    public R<BasePageVO<ArgumentVO>> list(@Validated ArgumentListReqDTO argumentListReqDTO) {
        log.info("请求参数{}", argumentListReqDTO);
        return R.ok(sysArgumentService.list(argumentListReqDTO));
    }

    /**
     * 编辑参数
     * @param argumentEditReqDTO
     * @return
     */
    @PutMapping("/edit")
    public R<Long> edit(@RequestBody @Validated ArgumentEditReqDTO argumentEditReqDTO) {
        log.info("请求参数{}", argumentEditReqDTO);
        return R.ok(sysArgumentService.edit(argumentEditReqDTO));
    }

    /**
     * 根据键名获取参数
     * @param configKey
     * @return
     */
    @Override
    public ArgumentDTO getByConfigKey(String configKey) {
        log.info("请求参数{}", configKey);
        return sysArgumentService.getByConfigKey(configKey);
    }

    /**
     * 根据键名列表获取参数列表
     * @param configKeys
     * @return
     */
    @Override
    public List<ArgumentDTO> getByConfigKeys(List<String> configKeys) {
        log.info("请求参数{}", configKeys);
        return sysArgumentService.getByConfigKeys(configKeys);
    }
}
