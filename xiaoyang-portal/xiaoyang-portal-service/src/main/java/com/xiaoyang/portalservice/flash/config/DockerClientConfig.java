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
     * docker 地址，两种形态：
     * unix:///var/run/docker.sock（同机，推荐）
     * tcp://ip:2376（远程，需证书）
     */
    @Value("${docker.host}")
    private String dockerHost;

    /**
     * 安全验证路径，仅 tcp 连接时需要
     */
    @Value("${docker.cert-path:}")
    private String dockerCertPath;

    /**
     * 是否启用 TLS 校验，仅 tcp 连接时生效
     */
    @Value("${docker.tls-verify:true}")
    private boolean tlsVerify;

    @Bean
    public DockerClient dockerClient() {
        log.info("Docker host: {}, tlsVerify: {}, certPath: {}", dockerHost, tlsVerify, dockerCertPath);
        if (StringUtils.isBlank(dockerHost)) {
            throw new ServiceException("Docker host is not set");
        }

        DefaultDockerClientConfig.Builder builder = DefaultDockerClientConfig.createDefaultConfigBuilder()
                .withDockerHost(dockerHost);

        // unix socket 连接不需要 TLS；只有 tcp 才挂证书，否则会因缺证书/证书不全退化成明文请求，
        // 打 TLS 端口会得到 400 Client sent an HTTP request to an HTTPS server
        if (!dockerHost.startsWith("unix://")) {
            if (tlsVerify) {
                if (StringUtils.isBlank(dockerCertPath)) {
                    throw new ServiceException("docker.cert-path 未配置，无法启用 TLS");
                }
                builder.withDockerTlsVerify(true).withDockerCertPath(dockerCertPath);
            } else {
                builder.withDockerTlsVerify(false);
            }
        }

        return DockerClientBuilder
                .getInstance(builder.build())
                .withDockerCmdExecFactory(new NettyDockerCmdExecFactory())
                .build();
    }
}
