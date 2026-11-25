package com.xiaoyang.portalservice.flash.agent.config;

import com.github.dockerjava.api.DockerClient;
import com.xiaoyang.commonredis.service.RedisService;
import com.xiaoyang.fileapi.feign.FileFeignClient;
import com.xiaoyang.portalservice.flash.agent.MultiAgentWorkflow;
import com.xiaoyang.portalservice.flash.mapper.AppMapper;
import com.xiaoyang.portalservice.flash.service.IGitHubService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MultiAgentWorkflowConfig {

    @Value("${app.preview.host}")
    private String previewHost;
    @Value("${app.preview.container-name}")
    private String containerName;

    @Bean
    public MultiAgentWorkflow multiAgentWorkflow(AppMapper appMapper,
                                                 ChatClient chatClient,
                                                 VectorStore vectorStore,
                                                 DockerClient dockerClient,
                                                 FileFeignClient fileFeignClient,
                                                 IGitHubService gitHubService,
                                                 RedisService redisService
    ) {
        return new MultiAgentWorkflow(
                appMapper,
                chatClient,
                vectorStore,
                dockerClient,
                containerName,
                previewHost,
                fileFeignClient,
                gitHubService,
                redisService
        );
    }
}
