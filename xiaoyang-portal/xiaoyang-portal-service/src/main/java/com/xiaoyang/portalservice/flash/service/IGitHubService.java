package com.xiaoyang.portalservice.flash.service;

import java.nio.file.Path;
import java.util.Map;

public interface IGitHubService {
    void commit(Long appId, Path appPath, Integer appType, Map<String, String> files);

    void pullUserAppCode(Long appId, Path userCodeBaseDir);

    void delete(Long appId);
}
