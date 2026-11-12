package com.xiaoyang.portalservice.flash.config;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientBuilder;
import com.github.dockerjava.netty.NettyDockerCmdExecFactory;
import com.xiaoyang.commondomain.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Slf4j
@Configuration
public class DockerClientConfig {

    /**
     * docker 地址
     */
    @Value("${docker.host}")
    private String dockerHost;

    /**
     * 安全验证路径
     */
    @Value("${docker.cert-path}")
    private String dockerCertPath;

    @Bean
    public DockerClient dockerClient() {
        log.info("Docker host: {}", dockerHost);
        if (StringUtils.isBlank(dockerHost)) {
            throw new ServiceException("Docker host is not set");
        }

        DefaultDockerClientConfig clientConfig = DefaultDockerClientConfig.createDefaultConfigBuilder()
                .withDockerHost(dockerHost)
                .withDockerTlsVerify(true)
                .withDockerCertPath(dockerCertPath)
                .build();
        return DockerClientBuilder
                .getInstance(clientConfig)
                .withDockerCmdExecFactory(new NettyDockerCmdExecFactory())
                .build();
    }
}
