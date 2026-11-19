package com.xiaoyang.portalservice.flash.agent.node;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.NodeAction;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.exception.ServiceException;
import com.xiaoyang.portalservice.flash.service.IGitHubService;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * 代码提交agent
 */
@Slf4j
public class CodeCommitAgent implements NodeAction {

    private IGitHubService gitHubService;

    public CodeCommitAgent(IGitHubService gitHubService) {
        this.gitHubService = gitHubService;
    }

    @Override
    public Map<String, Object> apply(OverAllState t) throws Exception {
        log.info("CodeCommitAgent begin");
        Boolean appGenerated = t.value("appGenerated", Boolean.class).orElse(null);
        if (!appGenerated) {
            throw new ServiceException("应用生成失败", ResultCode.ERROR.getCode());
        }

        Map<String, Object> result = new HashMap<>();
        try {
            Long appId = t.value("appId", Long.class).orElse(null);
            Path appPath = t.value("appPath", Path.class).orElse(null);
            Integer appType = t.value("appType", Integer.class).orElse(null);
            Map<String, String> files = t.value("files", Map.class).orElse(null);

            gitHubService.commit(appId, appPath, appType, files);

            result.put("codeCommit", true);
            result.put("status", "SUCCESS");
        } catch (Exception e) {
            result.put("codeCommit", false);
            result.put("status", "FAILED");
            result.put("error", e.getMessage());
        }
        log.info("CodeCommitAgent end");
        return result;
    }
}
