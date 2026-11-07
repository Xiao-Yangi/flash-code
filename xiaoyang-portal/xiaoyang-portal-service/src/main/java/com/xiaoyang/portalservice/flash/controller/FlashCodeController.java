package com.xiaoyang.portalservice.flash.controller;

import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.portalservice.flash.domain.dto.RequirementsDTO;
import com.xiaoyang.portalservice.flash.domain.vo.RequirementsVO;
import com.xiaoyang.portalservice.flash.service.IRequirementsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author xiaoyang
 * @since 2026-11-07
 */
@RestController
@RequestMapping("/flash")
public class FlashCodeController {

    @Autowired
    private IRequirementsService requirementsService;

    /**
     * 根据输入生成应用需求文档
     * @param input
     * @return
     */
    @PostMapping("/requirements/generate")
    public R<RequirementsVO> streamRequirements(@RequestParam String input) {
        RequirementsDTO requirementsDTO = requirementsService.generateRequirements(input);
        RequirementsVO requirementsVO = new RequirementsVO();
        BeanCopyUtil.copyProperties(requirementsDTO, requirementsVO);
        return R.ok(requirementsVO);
    }
}
