package com.xiaoyang.portalservice.flash.agent.node;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.NodeAction;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.github.dockerjava.api.DockerClient;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.exception.ServiceException;
import com.xiaoyang.commonredis.service.RedisService;
import com.xiaoyang.portalservice.flash.constants.AppConstants;
import com.xiaoyang.portalservice.flash.domain.entity.App;
import com.xiaoyang.portalservice.flash.mapper.AppMapper;
import com.xiaoyang.portalservice.flash.utils.AppBuildUtil;
import com.xiaoyang.portalservice.flash.utils.FileUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 应用构建agent
 */
@Slf4j
public class BuildPreviewAgent implements NodeAction {

    private DockerClient dockerClient;

    private String containerName;

    private String previewHost;

    private AppMapper appMapper;

    private RedisService redisService;

    public BuildPreviewAgent(DockerClient dockerClient, String containerName, String previewHost, AppMapper appMapper, RedisService redisService) {
        this.dockerClient = dockerClient;
        this.containerName = containerName;
        this.previewHost = previewHost;
        this.appMapper = appMapper;
        this.redisService = redisService;
    }

    @Override
    public Map<String, Object> apply(OverAllState t) throws Exception {
        log.info("BuildPreviewAgent begin");
        Boolean appGenerated = t.value("appGenerated", Boolean.class).orElse(null);
        if (!appGenerated) {
            throw new ServiceException("应用生成失败", ResultCode.ERROR.getCode());
        }

        Integer appType = t.value("appType", Integer.class).orElse(null);
        Long appId = t.value("appId", Long.class).orElse(null);
        Path appPath = t.value("appPath", Path.class).orElse(null);

        Map<String, Object> result = new HashMap<>();
        try {
            switch (appType) {
                case 0:
                    // 处理HTML应用
                    handleHtmlApp(appId, appPath);
                    break;
                case 1:
                    // 处理Vue3应用
                    handleVueApp(appId, appPath);
                    break;
                case 2:
                    // 处理Vue3 + SpringBoot应用
                    handleVueSpringApp(appId, appPath);
                    break;
                default:
                    throw new ServiceException("不支持应用类型:" + appType, ResultCode.ERROR.getCode());
            }
            String previewUrl = previewHost + appId + "/#/";

            appMapper.update(new LambdaUpdateWrapper<App>()
                    .eq(App::getId, appId)
                    .set(App::getPreviewUrl, previewUrl));

            log.info("删除应用详情缓存：{}", appId);
            redisService.deleteObject(AppConstants.APP_DETAIL_CACHE_KEY + appId);

            result.put("previewUrl", previewUrl);
            result.put("buildPreview", true);
            result.put("status", "SUCCESS");
        } catch (Exception e) {
            result.put("buildPreview", false);
            result.put("needFix", true);
            result.put("status", "FAILED");
            result.put("errorType", determineBuildErrorType(e));
            result.put("error", buildDetailedBuildErrorMessage(e, appType));
        }
        log.info("BuildPreviewAgent end");
        return result;
    }

    /**
     * 处理HTML应用
     * @param appId
     * @param appPath
     * @throws IOException
     */
    private void handleHtmlApp(Long appId, Path appPath) throws IOException {
        // 创建dist 目录，使目录结构一致
        Path targetPath = FileUtil.ensureAppDir(appId, "user-preview").resolve("dist");
        log.info("targetPath: {}", targetPath);

        if (!Files.exists(targetPath)) {
            Files.createDirectory(targetPath);
        }
        Path indexFile = appPath.resolve("index.html");
        if (!Files.exists(indexFile)) {
            throw new IOException("生成的应用缺少 index.html: " + indexFile.toAbsolutePath());
        }
        Path targetFile = targetPath.resolve("index.html");
        // 通过覆盖的方式复制文件
        Files.copy(indexFile, targetFile, StandardCopyOption.REPLACE_EXISTING);

        // 发布校验：目标文件必须存在，否则预览必然 404
        if (!Files.exists(targetFile)) {
            throw new IOException("预览发布失败，目标文件不存在: " + targetFile.toAbsolutePath());
        }
        log.info("预览发布成功，appId={}, index.html={}", appId, targetFile.toAbsolutePath());
    }

    /**
     * 处理Vue应用
     * @param appId
     * @param appPath
     * @throws IOException
     */
    private void handleVueApp(Long appId, Path appPath) throws IOException {
        AppBuildUtil.buildVuePro(appId, appPath, "user-preview");
    }

    /**
     * 处理Vue + SpringBoot应用
     * @param appId
     * @param appPath
     * @throws IOException
     */
    private void handleVueSpringApp(Long appId, Path appPath) throws IOException {
        // 处理前端
        // 1. 进入前端工程目录
        Path frontendPath = appPath.resolve("frontend");
        AppBuildUtil.buildVuePro(appId, frontendPath, "user-preview");

        // 处理后端
        // 1. 进入后端项目目录
        Path springPath = appPath.resolve("backend");
        AppBuildUtil.buildSpringBoot(appId, springPath, dockerClient, "user-preview", containerName);
    }

    private String determineBuildErrorType(Exception e) {
        String message = e.getMessage();
        if (message == null) {
            return "UNKNOWN_BUILD_ERROR";
        }

        String lowerMsg = message.toLowerCase(Locale.ROOT);
        if (lowerMsg.contains("npm") || lowerMsg.contains("dependency") || lowerMsg.contains("package")) {
            return "DEPENDENCY_ERROR";
        }
        if (lowerMsg.contains("maven") || lowerMsg.contains("pom.xml")) {
            return "MAVEN_BUILD_ERROR";
        }
        if (lowerMsg.contains("compile") || lowerMsg.contains("compilation")) {
            return "COMPILATION_ERROR";
        }
        if (lowerMsg.contains("port") || lowerMsg.contains("address already in use")) {
            return "PORT_CONFLICT_ERROR";
        }
        if (lowerMsg.contains("docker") || lowerMsg.contains("container")) {
            return "DOCKER_ERROR";
        }
        if (lowerMsg.contains("jar") || lowerMsg.contains("java")) {
            return "JAVA_RUNTIME_ERROR";
        }
        if (lowerMsg.contains("vite") || lowerMsg.contains("build failed")) {
            return "FRONTEND_BUILD_ERROR";
        }

        return "BUILD_ERROR";
    }

    private String buildDetailedBuildErrorMessage(Exception e, Integer appType) {
        StringBuilder sb = new StringBuilder();
        sb.append("应用类型: ").append(appType).append("\n");
        sb.append("错误类型: ").append(e.getClass().getSimpleName()).append("\n");
        sb.append("错误消息: ").append(e.getMessage()).append("\n");

        // 添加堆栈跟踪的前几行
        StackTraceElement[] stackTrace = e.getStackTrace();
        if (stackTrace != null && stackTrace.length > 0) {
            sb.append("堆栈跟踪:\n");
            int lines = Math.min(5, stackTrace.length);
            for (int i = 0; i < lines; i++) {
                sb.append("  at ").append(stackTrace[i].toString()).append("\n");
            }
        }

        // 如果有原因异常，也包含进来
        Throwable cause = e.getCause();
        if (cause != null) {
            sb.append("原因: ").append(cause.getClass().getSimpleName())
                    .append(": ").append(cause.getMessage()).append("\n");
        }

        // 针对不同错误类型添加提示
        String errorType = determineBuildErrorType(e);
        sb.append("\n可能的问题:\n");
        switch (errorType) {
            case "DEPENDENCY_ERROR":
                sb.append("- package.json 中的依赖配置可能有误\n");
                sb.append("- 依赖版本可能不兼容\n");
                sb.append("- npm registry 可能无法访问\n");
                break;
            case "MAVEN_BUILD_ERROR":
                sb.append("- pom.xml 配置可能有误\n");
                sb.append("- Java 版本可能不匹配\n");
                sb.append("- Maven 依赖下载失败\n");
                break;
            case "COMPILATION_ERROR":
                sb.append("- 代码存在语法错误\n");
                sb.append("- 导入的类或方法不存在\n");
                sb.append("- 类型不匹配\n");
                break;
            case "FRONTEND_BUILD_ERROR":
                sb.append("- vite.config.js 配置可能有误\n");
                sb.append("- Vue 组件语法错误\n");
                sb.append("- 资源引用路径错误\n");
                break;
            default:
                sb.append("- 检查日志以获取更多信息\n");
        }

        return sb.toString();
    }
}
