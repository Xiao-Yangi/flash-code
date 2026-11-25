package com.xiaoyang.mcpgiteeservice.config;

import com.xiaoyang.mcpgiteeservice.service.GiteeService;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GiteeMCPServerConfig {

    /**
     * 注册Gitee工具
     * @param giteeService
     * @return
     */
    @Bean
    public ToolCallbackProvider giteeTools(GiteeService giteeService) {
        return MethodToolCallbackProvider.builder().toolObjects(giteeService).build();
    }
}