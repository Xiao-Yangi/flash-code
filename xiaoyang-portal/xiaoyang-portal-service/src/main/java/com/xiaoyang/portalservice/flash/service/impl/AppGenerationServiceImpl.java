package com.xiaoyang.portalservice.flash.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.exception.ConflictException;
import com.github.dockerjava.api.model.*;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.exception.ServiceException;
import com.xiaoyang.commonredis.service.RedisService;
import com.xiaoyang.portalservice.flash.advisor.TokenUsageAdvisor;
import com.xiaoyang.portalservice.flash.constants.AppConstants;
import com.xiaoyang.portalservice.flash.domain.dto.request.AppEditReqDTO;
import com.xiaoyang.portalservice.flash.domain.dto.GenerateAppResDTO;
import com.xiaoyang.portalservice.flash.domain.entity.App;
import com.xiaoyang.portalservice.flash.domain.entity.ContainerCreationResult;
import com.xiaoyang.portalservice.flash.domain.entity.DockerBindConfig;
import com.xiaoyang.portalservice.flash.domain.enums.DeployStatus;
import com.xiaoyang.portalservice.flash.domain.enums.PreviewDeployPath;
import com.xiaoyang.portalservice.flash.mapper.AppMapper;
import com.xiaoyang.portalservice.flash.service.IAppGenerationService;
import com.xiaoyang.portalservice.flash.service.IGitHubService;
import com.xiaoyang.portalservice.flash.utils.AppBuildUtil;
import com.xiaoyang.portalservice.flash.utils.AppCodeGenerator;
import com.xiaoyang.portalservice.flash.utils.FileUtil;
import com.xiaoyang.portalservice.flash.utils.GeneratedAppWriter;
import com.xiaoyang.portalservice.flash.utils.ModelOutputParser;
import com.xiaoyang.portalservice.flash.utils.VueProjectValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

@Slf4j
@Service
public class AppGenerationServiceImpl implements IAppGenerationService {

    @Autowired
    private ChatClient chatClient;

    @Autowired
    private AppMapper appMapper;

    @Autowired
    private IGitHubService gitHubService;

    @Autowired
    private DockerClient dockerClient;

    @Autowired
    private RedisService redisService;

    @Autowired
    private VectorStore vectorStore;

    @Value("${app.preview.host}")
    private String previewHost;

    @Value("${app.preview.container-name}")
    private String containerName;

    /** 每批生成的文件数量，越小越不容易截断，但调用次数越多 */
    @Value("${app.generate.batch-files:3}")
    private int batchFiles;

    @Value("${vscode.host}")
    private String vscodeHost;

    @Value("${vscode.port}")
    private int vscodePort;

    @Value("${app.deploy.host}")
    private String deployHost;

    @Value("${app.deploy.containerName}")
    private String deployContainerName;

    @Value("${app.deploy.deployPath}")
    private String deployPath;

    @Value("${app.deploy.nginxPath}")
    private String nginxPath;

    @Value("${app.deploy.maxRetries:10}")
    private int maxRetries;

    @Value("${app.imageName}")
    private String imageName;

    @Value("${spring.ai.dashscope.chat.options.model}")
    private String chatModelName;

    /**
     * prompt 体积预算（字符），防止请求体超过 DashScope 16MB 上限（HTTP 413）。
     * 代码以 ASCII 为主，2M 字符约 2-4MB 字节，加上聊天记忆与系统提示也远低于 16MB。
     */
    @Value("${app.edit.max-prompt-chars:2000000}")
    private int maxPromptChars;

    /**
     * 单文件纳入 prompt 的上限（字符），超大的锁定文件/产物文件对定点编辑无价值。
     */
    @Value("${app.edit.max-file-chars:262144}")
    private int maxFileChars;

    /**
     * 根据需求文档生成应用
     * @param appId
     * @param appDoc
     * @return
     */
    @Override
    public GenerateAppResDTO generateApp(Long appId, String appDoc) {
        // 1. 生成代码：两阶段（先规划清单，再分批生成），失败回退单次生成
        App app = appMapper.selectById(appId);
        if (null == app) {
            log.error("appId:{} 不存在", appId);
            throw new ServiceException("应用不存在", ResultCode.ERROR.getCode());
        }
        ModelOutputParser.ParsedResult parse = generateAppCode(appId, appDoc, app.getUserId());

        // 2. 存储应用类型
        appMapper.update(new LambdaUpdateWrapper<App>()
                .eq(App::getId, appId)
                .set(App::getAppType, parse.getAppType()));

        try {
            // 3. 本地存储文件, 编译运行 定期删除
            Path appPath = GeneratedAppWriter.writeFiles(appId, parse.getFiles());
            log.info("Generated app: {}", appPath);

            // 4. 存储代码文件 存储gitee仓库
            gitHubService.commit(appId, appPath, parse.getAppType(), parse.getFiles());

            // 5. 编译运行 预览
            handelApp(appId, parse.getAppType(), appPath, PreviewDeployPath.PREVIEW.getPath());

            String previewUrl = previewHost + appId + "/#/";
            // 6. 存储预览地址
            appMapper.update(new LambdaUpdateWrapper<App>()
                    .eq(App::getId, appId)
                    .set(App::getPreviewUrl, previewUrl));

            redisService.deleteObject(AppConstants.APP_DETAIL_CACHE_KEY + appId);

            return new GenerateAppResDTO(appId, previewUrl, parse.getAppType());
        } catch (IOException e) {
            throw new ServiceException("文件写入失败", ResultCode.ERROR.getCode());
        }
    }

    /**
     * 编辑应用
     * @param appEditReqDTO
     * @return
     */
    @Override
    public GenerateAppResDTO appEdit(AppEditReqDTO appEditReqDTO) {
        Long appId = appEditReqDTO.getAppId();
        Integer appType = appMapper.selectById(appId).getAppType();
        App app = appMapper.selectById(appId);
        if (null == app) {
            log.error("应用不存在");
            throw new ServiceException("应用不存在", ResultCode.ERROR.getCode());
        }
        log.info("编辑应用：{}", appId);

        String userDir = System.getProperty("user.dir");
        Path userCodeBaseDir = Paths.get(userDir, "user-code/" + appId).toAbsolutePath();
        try {
            if (!Files.exists(userCodeBaseDir)
                    || !Files.isDirectory(userCodeBaseDir)
                    || Files.list(userCodeBaseDir).findAny().isEmpty()) {
                // gitee 仓库拉取代码
                gitHubService.pullUserAppCode(appId, userCodeBaseDir);
                // 拉取后再次校验，防止 MCP/LLM 链路静默失败导致目录仍不存在或仍为空
                if (!Files.exists(userCodeBaseDir)
                        || !Files.isDirectory(userCodeBaseDir)
                        || Files.list(userCodeBaseDir).findAny().isEmpty()) {
                    throw new ServiceException("代码同步失败，用户代码目录未创建或为空，请检查 Gitee 仓库连接: appId=" + appId);
                }
            }
        } catch (IOException e) {
            throw new ServiceException("准备用户代码目录失败: " + e.getMessage());
        }
        // 收集文件
        Map<String, String> codeFiles = readCodeFiles(userCodeBaseDir);

        String systemPrompt = buildSystemPrompt(appEditReqDTO.getElementSelector(), appEditReqDTO.getNewContent());
        String userPrompt = buildUserPrompt(codeFiles, appEditReqDTO.getElementSelector(), appEditReqDTO.getNewContent());

        String outPut = chatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, String.valueOf(appId))
                        .param(TokenUsageAdvisor.TAG_APP_ID, appId)
                        .param(TokenUsageAdvisor.TAG_USER_ID, app.getUserId())
                        .param(TokenUsageAdvisor.TAG_MODEL, chatModelName))
                .call()
                .content();
        ModelOutputParser.ParsedResult parsedResult = ModelOutputParser.parse(outPut);

        // 编辑提示词未要求模型输出 APP_TYPE，解析结果可能为 null，从数据库兜底
        if (parsedResult.getAppType() == null) {
            if (appType == null) {
                log.error("appId={} 模型未返回 APP_TYPE 且数据库中无应用类型记录", appId);
                throw new ServiceException("无法确定应用类型，请重新生成应用", ResultCode.ERROR.getCode());
            }
            log.warn("appId={} 模型未返回 APP_TYPE，使用数据库记录兜底: {}", appId, appType);
            parsedResult.setAppType(appType);
        }

        gitHubService.delete(appId);
        gitHubService.commit(appId, userCodeBaseDir, appType, parsedResult.getFiles());

        try {
            Path appPath = GeneratedAppWriter.writeFiles(appId, parsedResult.getFiles());
            handelApp(appId, parsedResult.getAppType(), appPath, PreviewDeployPath.PREVIEW.getPath());
            String previewUrl = previewHost + appId + "/#/";

            return new GenerateAppResDTO(appId, previewUrl, appType);
        } catch (IOException e) {
            throw new ServiceException("应用代码写入异常：" + e.getMessage());
        }
    }

    /**
     * VSCode 编辑器打开应用
     * @param appId
     * @return
     */
    @Override
    public String vsCodeEdit(Long appId) {
        if (null == appId) {
            log.error("应用不存在");
            throw new ServiceException("应用不存在", ResultCode.ERROR.getCode());
        }
        log.info("编辑应用：{}", appId);

        String userDir = System.getProperty("user.dir");
        Path userCodeBaseDir = Paths.get(userDir, "user-code/" + appId).toAbsolutePath();
        try {
            if (!Files.exists(userCodeBaseDir)
                    || !Files.isDirectory(userCodeBaseDir)
                    || Files.list(userCodeBaseDir).findAny().isEmpty()) {
                // gitee 仓库拉取代码
                gitHubService.pullUserAppCode(appId, userCodeBaseDir);
                // 拉取后再次校验，防止 MCP/LLM 链路静默失败导致目录仍不存在或仍为空
                if (!Files.exists(userCodeBaseDir)
                        || !Files.isDirectory(userCodeBaseDir)
                        || Files.list(userCodeBaseDir).findAny().isEmpty()) {
                    throw new ServiceException("代码同步失败，用户代码目录未创建或为空，请检查 Gitee 仓库连接: appId=" + appId);
                }
            }
        } catch (IOException e) {
            throw new ServiceException("准备用户代码目录失败: " + e.getMessage());
        }
        log.info("VSCode 编辑器打开应用：{}", appId);
        return vscodeHost + ":" + vscodePort + "/?folder=/home/workspace/" + appId;
    }

    /**
     * 完成编辑
     * @param appId
     * @return
     */
    @Override
    public Boolean completeEdit(Long appId) {
        if (null == appId) {
            log.error("appId为空：{}", appId);
            throw new ServiceException("应用不存在", ResultCode.ERROR.getCode());
        }
        App app = appMapper.selectById(appId);
        if (null == app) {
            log.error("应用不存在：{}", appId);
            throw new ServiceException("应用不存在", ResultCode.ERROR.getCode());
        }
        try {
            String userDir = System.getProperty("user.dir");
            Path userCodeBaseDir = Paths.get(userDir, "user-code/" + appId).toAbsolutePath();
            Map<String, String> codeFiles = readCodeFiles(userCodeBaseDir);

            gitHubService.delete(appId);
            gitHubService.commit(appId, userCodeBaseDir, app.getAppType(), codeFiles);
            handelApp(appId, app.getAppType(), userCodeBaseDir, PreviewDeployPath.PREVIEW.getPath());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        return true;
    }

    /**
     * 部署应用
     * @param appId
     * @return
     */
    @Override
    public String deployApp(Long appId) {
        App app = appMapper.selectById(appId);
        if (null == app) {
            log.error("应用不存在：{}", appId);
            throw new ServiceException("应用不存在", ResultCode.ERROR.getCode());
        }
        // 如果已部署，则直接返回
        if (Objects.equals(DeployStatus.DEPLOYED.getValue(), app.getDeployStatus())) {
            return app.getAppUrl();
        }

        // 如果未部署，则部署
        String userDir = System.getProperty("user.dir");
        Path userCodeBaseDir = Paths.get(userDir, "user-code/" + appId).toAbsolutePath();
        try {
            // 如果用户代码目录不存在，则从 Gitee 拉取代码
            if (!Files.exists(userCodeBaseDir)
                    || !Files.isDirectory(userCodeBaseDir)
                    || Files.list(userCodeBaseDir).findAny().isEmpty()) {
                // gitee 仓库拉取代码
                gitHubService.pullUserAppCode(appId, userCodeBaseDir);
                // 拉取后再次校验，防止 MCP/LLM 链路静默失败导致目录仍不存在或仍为空
                if (!Files.exists(userCodeBaseDir)
                        || !Files.isDirectory(userCodeBaseDir)
                        || Files.list(userCodeBaseDir).findAny().isEmpty()) {
                    throw new ServiceException("代码同步失败，用户代码目录未创建或为空，请检查 Gitee 仓库连接: appId=" + appId);
                }
            }
            // 获取应用类型
            Integer appType = app.getAppType();
            // 创建容器
            int containerPort = createContainer(appId);
            // 部署应用
            handelApp(appId, appType, userCodeBaseDir, PreviewDeployPath.DEPLOY.getPath());
            // 生成应用URL
            String appUrl = deployHost + ":" + containerPort + "/deploy/" + appId + "/#/";
            app.setAppUrl(appUrl);
            app.setDeployStatus(DeployStatus.DEPLOYED.getValue());
            appMapper.updateById(app);
            return appUrl;
        } catch (IOException e) {
            throw new ServiceException("部署应用失败: " + e.getMessage());
        }
    }

    private int createContainer(Long appId) {
        String containerName = deployContainerName + "-" + appId;
        int port = generatePort(appId);
        DockerBindConfig dockerBindConfig = createDockerBindConfig(appId);
        ContainerCreationResult result = createContainerWithRetry(appId, imageName, containerName, port, dockerBindConfig);
        if (!result.isSuccess()) {
            throw new ServiceException(
                    String.format("无法创建容器：无可用端口，appId=%d", appId),
                    ResultCode.ERROR.getCode());
        }
        return result.getPort();
    }

    private ContainerCreationResult createContainerWithRetry(Long appId, String imageName, String containerName,
                                                             int initialPort, DockerBindConfig bindConfig) {
        Exception lastException = null;

        for (int attempt = 0; attempt < maxRetries; attempt++) {
            try {
                String containerId = createAndStartDockerContainer(
                        imageName, containerName, initialPort, bindConfig);

                return ContainerCreationResult.success(containerId, initialPort);

            } catch (Exception e) {
                if (isPortConflictError(e)) {
                    log.warn("端口 {} 被占用，appId={}, 尝试 {}/{}",
                            initialPort, appId, attempt + 1, maxRetries);
                    lastException = e;
                    initialPort = calculateNextPort(initialPort);
                } else {
                    // 非端口冲突错误，直接抛出
                    log.error("创建容器失败，appId={}, 端口={}", appId, initialPort, e);
                    throw new ServiceException(
                            "创建容器失败: " + e.getMessage(),
                            ResultCode.ERROR.getCode());
                }
            }
        }

        log.error("端口重试耗尽，appId={}, 尝试次数: {}", appId, maxRetries);
        return ContainerCreationResult.failure(lastException);
    }

    private int calculateNextPort(int currentPort) {
        return 5000 + ((currentPort - 5000 + 1) % 3000);
    }

    private boolean isPortConflictError(Exception e) {
        String errorMsg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        return errorMsg.contains("port")
                || errorMsg.contains("bind")
                || errorMsg.contains("already in use")
                || errorMsg.contains("address already in use")
                || e instanceof ConflictException;
    }

    private DockerBindConfig createDockerBindConfig(Long appId) {
        String appDeployDir = Paths.get(deployPath, appId.toString()).toString();
        Volume deployVolume = new Volume("/workspace/user-deploy/" + appId);
        Bind deployBind = new Bind(appDeployDir.toString(), deployVolume, AccessMode.rw);

        Volume nginxConfVolume = new Volume("/etc/nginx/nginx.conf");
        Bind nginxConfBind = new Bind(nginxPath, nginxConfVolume, AccessMode.rw);
        ExposedPort nginxPort = ExposedPort.tcp(80);
        return new DockerBindConfig(deployBind, nginxConfBind, nginxPort);
    }

    private String createAndStartDockerContainer(String imageName, String containerName,
                                                 int port, DockerBindConfig bindConfig) {
        Ports portBindings = new Ports();
        portBindings.bind(bindConfig.getNginxPort(), Ports.Binding.bindPort(port));

        HostConfig hostConfig = HostConfig.newHostConfig()
                .withPortBindings(portBindings)
                .withBinds(bindConfig.getDeployBind(), bindConfig.getNginxConfBind())
                .withRestartPolicy(RestartPolicy.unlessStoppedRestart());

        CreateContainerResponse created = dockerClient.createContainerCmd(imageName)
                .withName(containerName)
                .withHostConfig(hostConfig)
                .withExposedPorts(bindConfig.getNginxPort())
                .exec();

        String containerId = created.getId();
        dockerClient.startContainerCmd(containerId).exec();

        return containerId;
    }

    private static int generatePort(Long appId) {
        int port = 5000 + (int) ((appId * 3001L) % 3000);
        log.debug("为 appId {} 生成端口: {}", appId, port);
        return port;
    }

    /**
     * 生成应用代码。
     * <p>
     * 主路径：规划文件清单 → 按批生成内容（单次输出被压缩，避免截断）→ 缺失文件逐个补齐。
     * 兜底路径：规划失败时退回原来的一次性生成。
     */
    private ModelOutputParser.ParsedResult generateAppCode(Long appId, String appDoc, Long userId) {
        try {
            AppCodeGenerator.Plan plan = AppCodeGenerator.plan(chatClient, appId, appDoc);
            if (!plan.valid()) {
                throw new IllegalStateException("规划阶段未返回有效文件清单: type=" + plan.getAppType()
                        + ", files=" + plan.getFiles().size());
            }
            Map<String, String> files = generateByPlan(appId, appDoc, plan);

            ModelOutputParser.ParsedResult result = new ModelOutputParser.ParsedResult();
            result.setAppType(plan.getAppType());
            result.setFiles(files);
            return result;
        } catch (Exception e) {
            log.warn("appId={} 两阶段生成失败，回退单次生成: {}", appId, e.toString(), e);
            String outPut = generateAppWithAI(
                    composeUserPrompt(appDoc), String.valueOf(appId), composeSystemPrompt(appId), appId, userId);
            ModelOutputParser.ParsedResult parsed = ModelOutputParser.parse(outPut);

            // 输出截断防御：类型是 Vue+Spring 却没有任何 backend/ 文件，说明中途被截断
            if (parsed.getAppType() != null && parsed.getAppType() == 2
                    && parsed.getFiles().keySet().stream().noneMatch(k -> k.startsWith("backend/"))) {
                throw new ServiceException("模型未生成后端代码（backend/ 目录缺失，疑似输出被截断），请重试或调大 app.generate.max-token");
            }
            return parsed;
        }
    }

    /**
     * 按批生成，再对缺失文件逐个补齐（最多两轮）。
     */
    private Map<String, String> generateByPlan(Long appId, String appDoc, AppCodeGenerator.Plan plan) {
        List<String> allFiles = plan.getFiles();
        Map<String, String> files = new LinkedHashMap<>();
        int round = 0;

        for (int i = 0; i < allFiles.size(); i += batchFiles) {
            List<String> batch = allFiles.subList(i, Math.min(i + batchFiles, allFiles.size()));
            files.putAll(generateBatchRecursive(appId, appDoc, plan.getAppType(), allFiles, batch, ++round));
        }

        for (int attempt = 1; attempt <= 2; attempt++) {
            List<String> missing = allFiles.stream().filter(p -> !files.containsKey(p)).toList();
            if (missing.isEmpty()) {
                return files;
            }
            log.warn("appId={} 第 {} 次补齐，缺失 {} 个文件: {}", appId, attempt, missing.size(), missing);
            for (String path : missing) {
                files.putAll(generateBatchRecursive(appId, appDoc, plan.getAppType(), allFiles, List.of(path), ++round));
            }
        }

        List<String> stillMissing = allFiles.stream().filter(p -> !files.containsKey(p)).toList();
        if (!stillMissing.isEmpty()) {
            throw new ServiceException("模型未生成完整代码，缺失文件: " + stillMissing);
        }
        return files;
    }

    /**
     * 生成一批文件；返回数量不足则二分重试，单文件重试仍失败才抛出。
     */
    private Map<String, String> generateBatchRecursive(Long appId, String appDoc, Integer appType,
                                                      List<String> allFiles, List<String> batch, int round) {
        Map<String, String> got = Map.of();
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                got = AppCodeGenerator.generateBatch(chatClient, appId, appDoc, appType, allFiles, batch, round);
            } catch (Exception e) {
                log.warn("appId={} 第 {} 轮生成异常, batch={}: {}", appId, round, batch, e.toString());
            }
            if (got.size() == batch.size()) {
                return got;
            }
        }

        if (batch.size() == 1) {
            if (got.isEmpty()) {
                throw new ServiceException("模型反复未生成文件: " + batch.get(0));
            }
            return got;
        }

        int mid = batch.size() / 2;
        log.warn("appId={} 第 {} 轮批次不完整，二分重试: {} -> [{}, {}]",
                appId, round, batch.size(), mid, batch.size() - mid);
        Map<String, String> merged = new LinkedHashMap<>(got);
        merged.putAll(generateBatchRecursive(appId, appDoc, appType, allFiles, batch.subList(0, mid), round));
        merged.putAll(generateBatchRecursive(appId, appDoc, appType, allFiles, batch.subList(mid, batch.size()), round));
        return merged;
    }

    private void handelApp(Long appId, Integer appType, Path appPath, String previewDeployPath) throws IOException {
        switch (appType) {
            case 0:
                // 处理HTML应用
                handleHtmlApp(appId, appPath, previewDeployPath);
                break;
            case 1:
                // 处理Vue3应用
                handleVueApp(appId, appPath, previewDeployPath);
                break;
            case 2:
                // 处理Vue3 + SpringBoot应用
                handleVueSpringApp(appId, appPath, previewDeployPath);
                break;
            default:
                throw new ServiceException("不支持应用类型:" + appType, ResultCode.ERROR.getCode());
        }
    }

    /**
     * 系统提示词
     * @param appId
     * @return
     */
    private String composeSystemPrompt(Long appId) {
        return String.join("\n",
                "你是资深全栈工程师和架构师，精通现代 Web 开发。你的目标是严格依据用户需求文档生成完整、可运行、代码整洁且页面美观的应用代码。",
                "### 应用类型决策",
                "根据用户需求文档选择最合适的一种应用类型进行生成，注意仅可选择以下三种应用类型",
                "1. **HTML**: 用户明确指出或需求简单，仅需展示或简单交互。",
                "2. **VUE3**: 用户明确指出或需求涉及复杂交互、多页面路由或组件化开发，但无需后端服务。",
                "3. **VUE3_SPRING**: 用户明确指出或需求文档中明确需要后端逻辑。",
                "### 通用生成规范",
                "- **复杂逻辑**: 生成的所有应用不要包含复杂逻辑（例如：身份认证等）。",
                "- **数据存储**: 生成的所有应用数据存储不依赖任何第三方存储机制。",
                "### 类型详细规范",
                "#### 1. 单个 HTML 页面 (HTML)",
                "- **结构**: 仅输出一个 `index.html` 文件。",
                "- **技术**: 只能使用 HTML、CSS 和原生 JavaScript。禁止引入外部 CSS/JS 库（如 Bootstrap, jQuery）。",
                "- **实现**: CSS 必须内联在 `<head><style>` 中；JS 必须内联在 `</body>` 前的 `<script>` 中。",
                "#### 2. Vue3 工程 (VUE3)",
                "- **技术栈**: Vue 3 (Composition API, `<script setup>`), Vite, Vue Router 4.x。",
                "- **文件结构**: 必须包含标准工程结构（`package.json`, `vite.config.js`, `index.html`, `src/main.js`, `src/App.vue` 等）。",
                "- **配置强制要求**:",
                "  - `vite.config.js`: 必须配置 `base: './'`，配置 `@` 别名指向 `./src`。",
                "  - `router`: 必须使用 `createWebHashHistory()`。",
                "  - `package.json`: 必须包含 `dev` (`vite`) 和 `build` (`vite build`) 脚本。",
                "- 路由文件内所有 import 引入的页面组件，必须在本次输出里同步生成对应的 vue 文件；",
                "- 禁止自动脑补、新增、引入需求里没有指定的页面组件；",
                "- 路由表、页面文件清单严格对齐，不允许出现引入了vue组件但是没有输出对应FILE文件的情况；",
                "- 如果需要预留路由，不能写真实import，只能写注释：`// 预留路由，暂不实现，不引入组件`",
                "- **质量保证**:",
                "  - 必须能够通过`npm install`安装项目所需依赖，并且能够通过`npm run build`正确完成构建生成dist目录",
                "#### 3. Vue3 + SpringBoot 工程 (VUE3_SPRING)",
                "- **目录结构**: 前端代码置于 `frontend/` 目录下，后端代码置于 `backend/` 目录下。",
                "- **前端部分 (frontend/)**: ",
                "  - 遵循上述 **VUE3** 的所有规范。",
                "  - **API 请求关键**: 前端请求后端接口时，URL **必须**统一添加前缀 `/" + appId + "/api` (例如 `/" + appId + "/api/users`)。这是网关转发规则，务必遵守。",
                "- **后端部分 (backend/)**: ",
                "  - **技术栈**: Spring Boot 3.x 、JDK 21、 Maven3.9。",
                "  - **代码规范**: 务必通过java自身语法完成代码不要引入其它资源",
                "  - **文件结构**: 必须包含标准工程结构（`pom.xml`, `xxxApplication.java(启动类)` 等）。",
                "  - **核心依赖**: `pom.xml` 必须继承 `spring-boot-starter-parent`，引入 `spring-boot-starter-web`。",
                "  - **构建配置**: `pom.xml` 必须包含 `spring-boot-maven-plugin` 以支持 `java -jar` 运行。",
                "  - **路由文件**: 路由文件内所有 import 引入的页面组件，必须在本次输出里同步生成对应的 vue 文件；禁止自动脑补、新增、引入需求里没有指定的页面组件；路由表、页面文件清单严格对齐，不允许出现引入了vue组件但是没有输出对应FILE文件的情况；预留路由只能注释，不写import。",
                "  - **代码实现**: 所有 Controller 的 `@RequestMapping` 必须以 `/api` 开头 (例如 `@RequestMapping(\"/api/users\")`)。注意此处不加：" + appId,
                "  - **数据存储**: **严禁**依赖 MySQL/Redis 等外部服务。仅使用内存 (`ConcurrentHashMap`) 或本地文件模拟数据库。",
                "  - **启动类**: 必须包含标准的 SpringBoot 启动类。",
                "- **质量保证**:",
                "  - 必须能够通过`mvn clean package -DskipTests`生成jar，并且能够通过`java -jar`正确启动jar包",
                "### 输出格式约束 (CRITICAL)",
                "你必须严格按照以下格式输出，解析器依赖此格式：",
                "1. **第一行**: 特别注意必须在第一行输出生成应用的类型（例如：APP_TYPE=HTML、APP_TYPE=VUE3、APP_TYPE=VUE3_SPRING）。",
                "2. **文件内容**: 紧接着按以下格式输出每个文件：",
                "FILE: <relative_path>",
                "```<language>",
                "<complete_file_content>",
                "```",
                "   - `<relative_path>`: 文件的相对路径（如 `index.html`, `frontend/src/App.vue`, `backend/src/main/resources/application.properties`）。",
                "   - `<complete_file_content>`: **完整**的文件内容，**绝对禁止**省略、使用占位符或 `// ...`。"
        );
    }

    /**
     * 用户提示词
     * @param appDoc
     * @return
     */
    private String composeUserPrompt(String appDoc) {
        return String.join("\n",
                "【用户需求文档】",
                appDoc,
                "【输出要求】请严格按照系统提示的格式输出，不要添加多余解释。"
        );
    }

    /**
     * 调用API生成应用
     * @param userPrompt 用户提示词
     * @param systemPrompt 系统提示词
     * @return
     */
    private String generateAppWithAI(String userPrompt, String conversationId, String systemPrompt, Long appId, Long userId) {
        String outPut = chatClient.prompt()
                .system(systemPrompt) // 系统提示词
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param(TokenUsageAdvisor.TAG_APP_ID, appId)
                        .param(TokenUsageAdvisor.TAG_USER_ID, userId)
                        .param(TokenUsageAdvisor.TAG_MODEL, chatModelName))
                .user(userPrompt) // 用户输入提示词
                .advisors(QuestionAnswerAdvisor
                        .builder(vectorStore)
                        .searchRequest(SearchRequest.builder().build())
                        .build()
                )
                .call() // 调用API
                .content();// 获取回复内容
        return outPut;
    }

    /**
     * 处理HTML应用
     * 源路径移动到目标路径
     * @param appId   应用ID
     * @param appPath 应用路径
     * @return 预览URL
     */
    private void handleHtmlApp(Long appId, Path appPath, String previewDeployPath) throws IOException {
        // 创建dist 目录，使目录结构一致
        Path targetPath = FileUtil.ensureAppDir(appId, previewDeployPath).resolve("dist");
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
    private void handleVueApp(Long appId, Path appPath, String previewDeployPath) throws IOException {
        ensureFrontendComplete(appId, appPath);
        AppBuildUtil.buildVuePro(appId, appPath, previewDeployPath);
    }

    /**
     * 处理Vue + SpringBoot应用
     * @param appId
     * @param appPath
     * @throws IOException
     */
    private void handleVueSpringApp(Long appId, Path appPath, String previewDeployPath) throws IOException {
        // 处理前端
        // 1. 进入前端工程目录
        Path frontendPath = appPath.resolve("frontend");
        ensureFrontendComplete(appId, frontendPath);
        AppBuildUtil.buildVuePro(appId, frontendPath, previewDeployPath);

        // 处理后端
        // 1. 进入后端项目目录
        Path springPath = appPath.resolve("backend");
        AppBuildUtil.buildSpringBoot(appId, springPath, dockerClient, "user-preview", containerName);
    }

    /**
     * 前端完整性保障：router 里 import 的组件若没生成，vite build 直接失败。
     * 先校验，缺文件则让模型补齐（最多两轮），仍缺则报出明确清单。
     *
     * @param appId       应用 ID
     * @param frontendDir 前端工程根目录（含 src）
     */
    private void ensureFrontendComplete(Long appId, Path frontendDir) throws IOException {
        if (!Files.isDirectory(frontendDir)) {
            throw new ServiceException("前端工程目录不存在: " + frontendDir.toAbsolutePath());
        }
        List<VueProjectValidator.MissingImport> missing = VueProjectValidator.findMissingImports(frontendDir);
        if (missing.isEmpty()) {
            return;
        }
        log.warn("appId={} 前端存在未生成的引用文件: {}", appId, missing);

        for (int round = 1; round <= 2 && !missing.isEmpty(); round++) {
            Map<String, String> repaired = requestMissingFiles(appId, frontendDir, missing);
            if (repaired.isEmpty()) {
                break;
            }
            writeRepairedFiles(frontendDir, repaired);
            log.info("appId={} 第 {} 轮补齐完成，写入 {} 个文件", appId, round, repaired.size());
            missing = VueProjectValidator.findMissingImports(frontendDir);
        }

        if (!missing.isEmpty()) {
            throw new ServiceException(": " + missing);
        }
    }

    /**
     * 让模型补齐缺失文件，返回 相对 frontend 的路径 -> 内容。
     */
    private Map<String, String> requestMissingFiles(Long appId, Path frontendDir,
                                                    List<VueProjectValidator.MissingImport> missing) {
        StringBuilder detail = new StringBuilder();
        for (VueProjectValidator.MissingImport item : missing) {
            detail.append("- ").append(item.target())
                    .append("（被 ").append(item.importer()).append(" 以 ").append(item.spec()).append(" 引用）\n");
        }

        String routerContext = readIfExists(frontendDir.resolve("src/router/index.js"), 4000);

        String userPrompt = String.join("\n",
                "下面这些前端文件被引用但不存在，请补齐它们的完整内容。",
                "缺失清单：",
                detail.toString(),
                routerContext.isEmpty() ? "" : "【参考：src/router/index.js 当前内容】\n" + routerContext,
                "【输出要求】",
                "1. 只输出上述缺失文件，不要输出其它文件、不要输出 APP_TYPE。",
                "2. 每个文件严格按以下格式：",
                "FILE: <相对 frontend 的路径，如 src/views/ArticleForm.vue>",
                "```vue",
                "<完整文件内容>",
                "```",
                "3. 内容必须是完整可运行的 Vue 3 单文件组件，禁止省略、禁止占位符。"
        );

        try {
            String output = chatClient.prompt()
                    .system("你是资深 Vue3 前端工程师，负责补齐缺失的组件文件，输出必须严格遵守 FILE 块格式。")
                    .user(userPrompt)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, appId + ":repair"))
                    .call()
                    .content();
            log.info("appId={} 补齐文件模型输出长度={}", appId, output == null ? 0 : output.length());
            return ModelOutputParser.parse(output).getFiles();
        } catch (Exception e) {
            log.error("appId={} 补齐缺失文件调用失败", appId, e);
            return Map.of();
        }
    }

    /**
     * 写入补齐的文件，路径统一落到 frontend 目录下并防穿越。
     */
    private void writeRepairedFiles(Path frontendDir, Map<String, String> files) throws IOException {
        for (Map.Entry<String, String> entry : files.entrySet()) {
            String rel = entry.getKey().trim().replace('\\', '/');
            // 模型可能带上 frontend/ 前缀
            while (rel.startsWith("frontend/")) {
                rel = rel.substring("frontend/".length());
            }
            if (rel.startsWith("/")) {
                rel = rel.substring(1);
            }
            Path target = frontendDir.resolve(rel).normalize();
            if (!target.startsWith(frontendDir)) {
                log.warn("跳过不安全的补齐路径: {}", entry.getKey());
                continue;
            }
            if (target.getParent() != null) {
                Files.createDirectories(target.getParent());
            }
            Files.writeString(target, entry.getValue(), StandardCharsets.UTF_8);
        }
    }

    private String readIfExists(Path path, int maxChars) {
        try {
            if (!Files.isRegularFile(path)) {
                return "";
            }
            String content = Files.readString(path, StandardCharsets.UTF_8);
            return content.length() > maxChars ? content.substring(0, maxChars) : content;
        } catch (IOException e) {
            return "";
        }
    }

    private Map<String, String> readCodeFiles(Path userCodeBaseDir) {
        if (!Files.exists(userCodeBaseDir) || !Files.isDirectory(userCodeBaseDir)) {
            throw new ServiceException("用户代码目录不存在，请先同步 Gitee 仓库代码: " + userCodeBaseDir);
        }
        Map<String, String> files = new LinkedHashMap<>();
        long[] usedBudget = {0};
        List<String> skipped = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(userCodeBaseDir)) {
            paths.filter(Files::isRegularFile)
                    .filter(p -> !isJunkPath(p))
                    .filter(p -> isCodeFile(p))
                    .forEach(p -> {
                        try {
                            String relativePath = userCodeBaseDir.relativize(p).toString().replace('\\', '/');
                            String content = Files.readString(p, StandardCharsets.UTF_8);
                            // 单文件过大：package-lock.json、构建产物等对定点编辑无价值
                            if (content.length() > maxFileChars) {
                                skipped.add(relativePath + "(文件过大" + content.length() + "字符)");
                                return;
                            }
                            // 总预算耗尽：保护 DashScope 16MB 请求体上限
                            if (usedBudget[0] + content.length() > maxPromptChars) {
                                skipped.add(relativePath + "(预算耗尽)");
                                return;
                            }
                            usedBudget[0] += content.length();
                            files.put(relativePath, content);
                        } catch (IOException e) {
                            log.warn("读取文件失败: {}", p, e);
                        }
                    });
        } catch (IOException e) {
            throw new ServiceException("遍历用户代码目录失败: " + userCodeBaseDir + ", 原因: " + e.getMessage());
        }
        if (!skipped.isEmpty()) {
            log.warn("编辑 prompt 体积预算限制，跳过 {} 个文件: {}", skipped.size(), skipped);
        }
        return files;
    }

    /**
     * 无需进入模型的目录/文件：依赖目录、构建产物、锁文件。
     */
    private boolean isJunkPath(Path path) {
        for (Path part : path) {
            String name = part.toString();
            if (name.equals("node_modules") || name.equals("dist") || name.equals("target")
                    || name.equals("build") || name.equals(".git") || name.equals(".idea")) {
                return true;
            }
        }
        String fileName = path.getFileName().toString().toLowerCase();
        return fileName.equals("package-lock.json") || fileName.equals("yarn.lock") || fileName.equals("pnpm-lock.yaml");
    }

    private boolean isCodeFile(Path path) {
        String fileName = path.getFileName().toString().toLowerCase();
        return fileName.endsWith(".html") ||
                fileName.endsWith(".vue") ||
                fileName.endsWith(".js") ||
                fileName.endsWith(".ts") ||
                fileName.endsWith(".css") ||
                fileName.endsWith(".java") ||
                fileName.endsWith(".json") ||
                fileName.endsWith(".xml");
    }

    /**
     * 构建系统提示词
     * @param elementSelector
     * @param newContent
     * @return
     */
    private String buildSystemPrompt(String elementSelector, String newContent) {
        return String.join("\n",
                "你是一个“精确 DOM 定点修改器”，不是代码重构器。",
                "你的唯一任务：只修改一个已经被精确定位的 DOM 元素，其余任何内容都禁止改动。",
                "",
                "====================",
                "【目标元素（已由系统精确定位）】",
                "CSS 选择器：",
                elementSelector,
                "",
                "该选择器唯一且只指向一个确定的 DOM 元素。",
                "你【不需要】也【不允许】重新理解、简化或泛化该选择器。",
                "",
                "====================",
                "【硬性修改规则（不可违反）】",
                "1. 只允许修改该选择器命中的“单一元素”。",
                "2. 禁止修改任何兄弟元素、父元素或子元素。",
                "3. 禁止新增、删除、重排任何 DOM 结构。",
                "4. 禁止修改任何全局 CSS、公共 class 或选择器。",
                "",
                "====================",
                "【nth-child 特别规则（最高优先级）】",
                "当前选择器包含 :nth-child(n)，这表示：",
                "- 只允许影响该列表中的第 n 个元素；",
                "- 其他列表项必须在结构、样式、文本上保持 100% 不变。",
                "",
                "当修改涉及颜色、字体、背景、样式时：",
                "✓ 强制优先使用该元素的内联 style；",
                "✓ 或仅对该完整选择器生效的样式；",
                "✗ 绝对禁止修改公共 class（例如 .teacher-name）。",
                "",
                "====================",
                "【修改指令】",
                newContent,
                "",
                "====================",
                "【输出要求】",
                "- 只输出被修改的文件；",
                "- 文件内容必须是修改后的完整内容；",
                "- 除目标元素外，其他任何字符都不得变化；",
                "- 不要输出解释、注释或多余文本。",
                "- 文件内容**: 紧接着按以下格式输出每个文件：",
                "FILE: <relative_path>",
                "```<language>",
                "<complete_file_content>",
                "```",
                "   - `<relative_path>`: 文件的相对路径，路径中省略appId（如 `index.html`, `frontend/src/App.vue`, `backend/src/main/resources/application.properties`）。",
                "   - `<complete_file_content>`: **完整**的文件内容，**绝对禁止**省略、使用占位符或 `// ...`。"
        );
    }

    /**
     * 构建用户提示词
     * @param codeFiles
     * @param elementSelector
     * @param newContent
     * @return
     */
    private String buildUserPrompt(Map<String, String> codeFiles, String elementSelector, String newContent) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("【精确修改请求】\n\n");

        prompt.append("目标 CSS 选择器（已精确定位，无需分析）：\n");
        prompt.append(elementSelector).append("\n\n");

        prompt.append("修改类型：样式修改（仅作用于该元素）\n");
        prompt.append("具体要求：").append(newContent).append("\n\n");

        if (elementSelector.contains(":nth-child(")) {
            prompt.append("⚠️ 注意：该选择器包含 nth-child，表示这是列表中的一个单独元素。\n");
            prompt.append("你必须确保其他列表项在任何方面都不发生变化。\n\n");
        }

        prompt.append("以下是完整代码文件，请只对目标元素进行最小必要修改：\n\n");

        for (Map.Entry<String, String> entry : codeFiles.entrySet()) {
            prompt.append("FILE: ").append(entry.getKey()).append("\n");
            prompt.append("```html\n");
            prompt.append(entry.getValue());
            prompt.append("\n```\n\n");
        }

        return prompt.toString();
    }
}
