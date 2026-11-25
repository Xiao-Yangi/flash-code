package com.xiaoyang.portalservice.flash.config;

import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Duration;

/**
 * REST客户端配置
 */
@Configuration
public class RestClientConfig {

    /**
     * 配置REST客户端的请求超时时间
     * @return
     */
    @Bean
    public RestClientCustomizer restClientCustomizer() {
        return restClientBuilder -> {
            restClientBuilder.requestFactory(ClientHttpRequestFactories.get(
                ClientHttpRequestFactorySettings.DEFAULTS
                    .withConnectTimeout(Duration.ofSeconds(10))    // 连接超时
                    .withReadTimeout(Duration.ofSeconds(300))      // 读取超时 5 分钟（最关键！）
            ));
        };
    }
}