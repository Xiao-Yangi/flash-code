package com.xiaoyang.portalservice.flash.service.impl;

import java.util.Map;

public interface IGitHubService {
    void commit(Long appId, Map<String, String> files);
}
