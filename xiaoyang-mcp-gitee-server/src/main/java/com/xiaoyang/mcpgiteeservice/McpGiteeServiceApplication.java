package com.xiaoyang.mcpgiteeservice;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Slf4j
@SpringBootApplication
public class McpGiteeServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(McpGiteeServiceApplication.class, args);
        log.info("Mcp Gitee 服务启动成功");
    }
}
