package com.xiaoyang.portalservice.flash.controller;

import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.portalservice.flash.domain.dto.request.AppEditReqDTO;
import com.xiaoyang.portalservice.flash.domain.dto.GenerateAppResDTO;
import com.xiaoyang.portalservice.flash.domain.dto.RequirementsDTO;
import com.xiaoyang.portalservice.flash.domain.vo.GenerateAppResVO;
import com.xiaoyang.portalservice.flash.domain.vo.RequirementsVO;
import com.xiaoyang.portalservice.flash.service.IAppGenerationService;
import com.xiaoyang.portalservice.flash.service.IRequirementsService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * @author xiaoyang
 * @since 2026-11-07
 */
@RestController
@RequestMapping("/flash")
public class FlashCodeController {

    @Autowired
    private IRequirementsService requirementsService;

    @Autowired
    private IAppGenerationService appGenerationService;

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

    /**
     * 根据需求文档生成应用
     * @param appId 应用ID
     * @param appDoc 需求文档
     * @return
     */
    @PostMapping("/app/generate")
    public R<GenerateAppResVO> generateApp(@RequestParam Long appId,
                                           @RequestParam String appDoc) {
        GenerateAppResDTO generateAppResDTO = appGenerationService.generateApp(appId, appDoc);
        GenerateAppResVO generateAppResVO = new GenerateAppResVO();
        BeanCopyUtil.copyProperties(generateAppResDTO, generateAppResVO);
        return R.ok(generateAppResVO);
    }

    /**
     * AI驱动应用编辑
     * @param appEditReqDTO
     * @return
     */
    @PutMapping("/apps/edit")
    public R<GenerateAppResVO> appEdit(@RequestBody AppEditReqDTO appEditReqDTO) {
        GenerateAppResDTO generateAppResDTO = appGenerationService.appEdit(appEditReqDTO);
        GenerateAppResVO generateAppResVO = new GenerateAppResVO();
        BeanCopyUtil.copyProperties(generateAppResDTO, generateAppResVO);
        return R.ok(generateAppResVO);
    }

    /**
     * 获取代码
     * @param vsCodeEditReqDTO
     * @return
     */
    @PostMapping("/apps/vscode/edit")
    public R<String> vsCodeEdit(@RequestBody AppEditReqDTO vsCodeEditReqDTO) {
        return R.ok(appGenerationService.vsCodeEdit(vsCodeEditReqDTO.getAppId()));
    }

    /**
     * 完成应用编辑
     *
     * @param appEditReqDTO
     * @return
     */
    @PostMapping("/app/complete-edit")
    public R<Boolean> completeEdit(@RequestBody AppEditReqDTO appEditReqDTO) {
        return R.ok(appGenerationService.completeEdit(appEditReqDTO.getAppId()));
    }

    /**
     * 部署应用
     * @param appReqDTO
     * @return
     */
    @PostMapping("/apps/deploy")
    public R<String> deployApp(@RequestBody @Validated AppEditReqDTO appReqDTO) {
        return R.ok(appGenerationService.deployApp(appReqDTO.getAppId()));
    }
}
