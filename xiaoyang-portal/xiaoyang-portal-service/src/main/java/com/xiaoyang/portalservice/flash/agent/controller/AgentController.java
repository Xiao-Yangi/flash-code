package com.xiaoyang.portalservice.flash.agent.controller;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.commondomain.exception.ServiceException;
import com.xiaoyang.portalservice.flash.agent.MultiAgentWorkflow;
import com.xiaoyang.portalservice.flash.domain.vo.GenerateAppResVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/agent/flash")
public class AgentController {

    @Autowired
    private MultiAgentWorkflow multiAgentWorkflow;

    /**
     * agent工作流生成应用
     * @param appId
     * @param appDoc
     * @return
     */
    @PostMapping("/app/generate")
    public R<GenerateAppResVO> generateApp(@RequestParam Long appId,
                                           @RequestParam String appDoc) {
        // todo 工作流

        // 初始化数据
        Map<String, Object> initStateData = new LinkedHashMap<>();
        initStateData.put("appId", appId);
        initStateData.put("appDoc", appDoc);
        OverAllState overAllState = new OverAllState(initStateData);
        OverAllState result = multiAgentWorkflow.execute(overAllState);
        return R.ok(convert2To(appId, result));
    }

    private GenerateAppResVO convert2To(Long appId, OverAllState result) {
        String status = result.value("status", String.class).orElse(null);
        if (!"SUCCESS".equals(status)) {
            String errMsg = result.value("error", String.class).orElse(null);
            throw new ServiceException("工作流执行失败:" + errMsg);
        }
        Integer appType = result.value("appType", Integer.class).orElse(null);
        String previewUrl = result.value("previewUrl", String.class).orElse(null);
        return new GenerateAppResVO(appId,previewUrl, appType);
    }
}
