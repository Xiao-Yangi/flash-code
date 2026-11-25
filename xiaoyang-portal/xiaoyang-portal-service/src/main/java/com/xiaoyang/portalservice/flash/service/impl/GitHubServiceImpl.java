package com.xiaoyang.portalservice.flash.service.impl;

import com.xiaoyang.commoncore.utils.JsonUtil;
import com.xiaoyang.commondomain.exception.ServiceException;
import com.xiaoyang.portalservice.flash.domain.dto.FileInfoDTO;
import com.xiaoyang.portalservice.flash.service.IGitHubService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class GitHubServiceImpl implements IGitHubService {

    private static final String SYSTEM_PROMPT =
            "你是一个代码提交助手，负责调用 commitFile 工具将代码提交到 Gitee 仓库。" +
            "必须把用户给出的 files 数组原样放进工具参数：不新增文件、不删减文件、不修改文件内容、不省略任何字符。" +
            "不要输出任何解释，只调用工具。";

    /** 单批提交失败后的最大重试次数 */
    private static final int MAX_ATTEMPTS = 3;

    /** 解析 commitFile 返回值："提交完成，共 3 个文件，成功 3 个，失败 0 个。" */
    private static final Pattern FAILED_PATTERN = Pattern.compile("失败\\s*(\\d+)");
    private static final Pattern SUCCESS_PATTERN = Pattern.compile("成功\\s*(\\d+)");

    /** 单次请求允许携带的最大源码字符数，超过则拆分 */
    @Value("${gitee.commit.batch-chars:6000}")
    private int batchChars;

    /** 单个文件允许走 LLM 的最大字符数，超过则直连 MCP 工具提交（不经过模型输出） */
    @Value("${gitee.commit.single-file-chars:12000}")
    private int singleFileChars;

    @Autowired
    @Qualifier("giteeCommitChatClient")
    private ChatClient chatClient;

    @Autowired(required = false)
    private List<ToolCallbackProvider> toolCallbackProviders;

    @Value("${gitee.user-code.owner}")
    private String userAppCodeOwner;

    @Value("${gitee.user-code.rpo}")
    private String userAppCodeRpo;

    @Value("${gitee.user-code.branch}")
    private String userAppCodeBranch;

    /**
     * 提交代码到 Gitee 仓库
     * @param appId
     * @param appPath
     * @param appType
     * @param files
     */
    @Override
    public void commit(Long appId, Path appPath, Integer appType, Map<String, String> files) {
        if (files == null || files.isEmpty()) {
            return;
        }
        List<FileInfoDTO> fileInfoDTOList = collectFiles(appId, appPath, files);
        if (CollectionUtils.isEmpty(fileInfoDTOList)) {
            return;
        }
        String commitMessage = String.format("提交应用代码 - appId: %d, 类型: %d", appId, appType);

        // 超长文件（如单文件 HTML 应用）直连 MCP 工具提交，绕过模型输出上限
        List<FileInfoDTO> llmFiles = new ArrayList<>();
        for (FileInfoDTO dto : fileInfoDTOList) {
            int len = dto.getContent() == null ? 0 : dto.getContent().length();
            if (len > singleFileChars) {
                log.info("[commit] appId={} 文件过大({} 字符)，直连提交: {}", appId, len, dto.getFilePath());
                submitDirect(appId, List.of(dto), commitMessage);
            } else {
                llmFiles.add(dto);
            }
        }
        submitInBatches(appId, llmFiles, commitMessage);
        log.info("[commit] appId={} 全部文件提交完成, 文件数={}", appId, fileInfoDTOList.size());
    }

    /**
     * 从 Gitee 仓库拉取用户应用代码
     * @param appId
     * @param userCodeBaseDir
     */
    @Override
    public void pullUserAppCode(Long appId, Path userCodeBaseDir) {
        try {
            String systemPrompt = "你是一个代码同步助手，负责调用 pullUserAppCode 工具从 Gitee 仓库同步代码到本地。并且请务必调用此工具";
            String userPrompt = String.format(
                    "请调用 pullUserAppCode 工具，将 flash-user-code 仓库中 appId=%s 的代码同步到目录 \"%s\"。\n" +
                            "工具参数如下：\n" +
                            "- owner: \"%s\"\n" +
                            "- repo: \"%s\"\n" +
                            "- branch: \"%s\"\n" +
                            "- appId: \"%s\"\n" +
                            "- targetDir: \"%s\"\n" +
                            "特别注意：请直接调用该工具并返回工具输出，不要添加其他说明。",
                    appId, userCodeBaseDir, userAppCodeOwner, userAppCodeRpo, userAppCodeBranch, appId, userCodeBaseDir
            );
            String result = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, String.valueOf(appId)))
                    .call()
                    .content();
            log.debug("MCP pullUserAppCode 调用结果: {}", result);
        } catch (Exception e) {
            log.error("调用 MCP commitFile 失败: {}", e.getMessage(), e);
            throw new RuntimeException("调用 MCP commitFile 失败: " + e.getMessage(), e);
        }
    }
    @Override
    public void delete(Long appId) {
        try {
            String systemPrompt = "你是一个代码删除助手，负责调用 deleteDirectory 工具删除 Gitee 仓库中的指定目录。请严格按照用户提供的参数调用工具，不要添加任何解释。";

            String userPrompt = String.format(
                    "请调用 deleteDirectory 工具，将 flash-app-code 仓库中 appId=%s 对应目录删除。\n" +
                            "工具参数如下：\n" +
                            "- owner: \"%s\"\n" +
                            "- repo: \"%s\"\n" +
                            "- branch: \"%s\"\n" +
                            "- dirPath: \"%s\"\n" +
                            "- message: \"%s\"\n" +
                            "特别注意：请直接调用该工具并返回工具输出，不要添加其他说明。",
                    appId,
                    userAppCodeOwner,
                    userAppCodeRpo,
                    userAppCodeBranch,
                    appId, // 目录就是 appId
                    "删除应用代码 appId=" + appId
            );

            String result = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, String.valueOf(appId)))
                    .call()
                    .content();

            log.debug("MCP deleteDirectory 调用结果: {}", result);

        } catch (Exception e) {
            log.error("调用 MCP deleteDirectory 失败: {}", e.getMessage(), e);
            throw new RuntimeException("调用 MCP deleteDirectory 失败: " + e.getMessage(), e);
        }
    }

    /**
     * 读取源码文件。读取失败直接抛出，避免"少提交文件"被静默忽略。
     */
    private List<FileInfoDTO> collectFiles(Long appId, Path appPath, Map<String, String> files) {
        List<FileInfoDTO> list = new ArrayList<>(files.size());
        for (String filePath : files.keySet()) {
            String content;
            try {
                content = Files.readString(appPath.resolve(filePath));
            } catch (Exception e) {
                log.error("[commit] 读取文件失败 appId={} file={}", appId, filePath, e);
                throw new ServiceException("提交应用代码失败，读取文件异常: " + filePath);
            }
            if (content.length() > singleFileChars) {
                log.info("[commit] appId={} 文件超过 LLM 上限, 将直连提交: {} ({} 字符)",
                        appId, filePath, content.length());
            }
            FileInfoDTO dto = new FileInfoDTO();
            dto.setFilePath(appId + "/" + filePath);
            dto.setContent(content);
            list.add(dto);
        }
        return list;
    }

    /**
     * 按字符预算分批提交。
     */
    private void submitInBatches(Long appId, List<FileInfoDTO> fileInfoDTOList, String commitMessage) {
        List<List<FileInfoDTO>> batches = partition(fileInfoDTOList);
        log.info("[commit] appId={} 文件数={} 拆分为 {} 批提交", appId, fileInfoDTOList.size(), batches.size());
        for (int i = 0; i < batches.size(); i++) {
            List<FileInfoDTO> batch = batches.get(i);
            log.info("[commit] appId={} 提交第 {}/{} 批, 文件数={}, 字符数={}",
                    appId, i + 1, batches.size(), batch.size(), charCount(batch));
            submitBatch(appId, batch, commitMessage);
        }
    }

    /**
     * 分批：累加字符数不超过 batchChars；单个文件独占一批。
     */
    private List<List<FileInfoDTO>> partition(List<FileInfoDTO> files) {
        List<List<FileInfoDTO>> batches = new ArrayList<>();
        List<FileInfoDTO> current = new ArrayList<>();
        int currentChars = 0;
        for (FileInfoDTO file : files) {
            int len = file.getContent() == null ? 0 : file.getContent().length();
            if (!current.isEmpty() && currentChars + len > batchChars) {
                batches.add(current);
                current = new ArrayList<>();
                currentChars = 0;
            }
            current.add(file);
            currentChars += len;
        }
        if (!current.isEmpty()) {
            batches.add(current);
        }
        return batches;
    }

    /**
     * 提交一批：失败重试 MAX_ATTEMPTS 次；仍失败且批次可拆则二分降级，单文件仍失败则抛出。
     */
    private void submitBatch(Long appId, List<FileInfoDTO> batch, String commitMessage) {
        Exception last = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                String result = callCommitTool(appId, batch, commitMessage);
                log.info("[commit] appId={} 提交成功, 文件数={}, 结果={}", appId, batch.size(), brief(result));
                return;
            } catch (Exception e) {
                last = e;
                log.warn("[commit] appId={} 第 {}/{} 次提交失败, 文件数={}, 字符数={}, 原因={}",
                        appId, attempt, MAX_ATTEMPTS, batch.size(), charCount(batch), e.toString());
            }
        }
        if (batch.size() > 1) {
            int mid = batch.size() / 2;
            log.warn("[commit] appId={} 批次提交失败，二分降级: {} -> [{}, {}]",
                    appId, batch.size(), mid, batch.size() - mid);
            submitBatch(appId, batch.subList(0, mid), commitMessage);
            submitBatch(appId, batch.subList(mid, batch.size()), commitMessage);
            return;
        }
        // 单文件 LLM 链路重试耗尽，直连兜底
        log.warn("[commit] appId={} LLM 链路重试耗尽，降级直连提交, 文件={}", appId, batch.get(0).getFilePath());
        try {
            submitDirect(appId, batch, commitMessage);
        } catch (Exception directEx) {
            String cause = last == null ? "unknown" : last.getMessage();
            throw new ServiceException("调用Mcp commitFile失败: " + cause + "; 直连兜底也失败: " + directEx.getMessage());
        }
    }

    /**
     * 单次 LLM 调用，返回工具执行结果。
     */
    private String callCommitTool(Long appId, List<FileInfoDTO> batch, String commitMessage) {
        String filesJson = JsonUtil.obj2String(batch);
        log.debug("[commit] appId={} 请求字符数={}", appId, filesJson.length());
        String userPrompt = String.format(
                "请调用 commitFile 工具将代码提交到 Gitee 仓库。\n\n" +
                        "工具参数说明：\n" +
                        "- owner（仓库所有者）: \"%s\"\n" +
                        "- repo（仓库名称）: \"%s\"\n" +
                        "- branch（目标分支）: \"%s\"\n" +
                        "- message（提交信息）: \"%s\"\n" +
                        "- files（文件列表，必须与本条消息给出的 JSON 完全一致）: %s\n\n" +
                        "要求：files 中每个 filePath 与 content 必须原样传入，禁止改写、精简、省略或合并文件；" +
                        "不要输出解释，直接调用 commitFile。",
                userAppCodeOwner, userAppCodeRpo, userAppCodeBranch, commitMessage, filesJson
        );

        String result = chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(userPrompt)
                .call()
                .content();

        if (result == null || result.isBlank()) {
            throw new IllegalStateException("模型未返回内容（可能输出被截断）");
        }
        validateToolResult(result, batch.size());
        return result;
    }

    /**
     * 直连 MCP 工具提交（不经过 LLM）。
     * 用于两类场景：1. 超长文件，模型输出装不下；2. LLM 链路重试耗尽后的兜底。
     */
    private void submitDirect(Long appId, List<FileInfoDTO> batch, String commitMessage) {
        ToolCallback tool = findCommitTool();
        Map<String, Object> args = new HashMap<>();
        args.put("owner", userAppCodeOwner);
        args.put("repo", userAppCodeRpo);
        args.put("branch", userAppCodeBranch);
        args.put("message", commitMessage);
        args.put("files", batch);

        String result = tool.call(JsonUtil.obj2String(args));
        validateToolResult(result, batch.size());
        log.info("[commit] appId={} 直连提交成功, 文件数={}", appId, batch.size());
    }

    /**
     * 在已注册的 MCP 工具回调中定位 commitFile。
     */
    private ToolCallback findCommitTool() {
        if (toolCallbackProviders != null) {
            for (ToolCallbackProvider provider : toolCallbackProviders) {
                for (ToolCallback callback : provider.getToolCallbacks()) {
                    if (callback.getToolDefinition().name().endsWith("commitFile")) {
                        return callback;
                    }
                }
            }
        }
        throw new ServiceException("未找到 commitFile 工具，无法直连提交");
    }

    /**
     * commitFile 返回 "提交完成，共 N 个文件，成功 N 个，失败 N 个。"，据此判定本批是否真的提交成功。
     */
    private void validateToolResult(String result, int expectCount) {
        if (result == null || result.isBlank()) {
            throw new IllegalStateException("工具未返回内容");
        }
        Matcher failed = FAILED_PATTERN.matcher(result);
        if (failed.find() && Integer.parseInt(failed.group(1)) > 0) {
            throw new IllegalStateException("工具执行返回失败: " + brief(result));
        }
        Matcher success = SUCCESS_PATTERN.matcher(result);
        if (success.find() && Integer.parseInt(success.group(1)) < expectCount) {
            throw new IllegalStateException(String.format("工具执行成功数不足(%s/%d): %s",
                    success.group(1), expectCount, brief(result)));
        }
    }

    private int charCount(List<FileInfoDTO> batch) {
        int sum = 0;
        for (FileInfoDTO dto : batch) {
            sum += dto.getContent() == null ? 0 : dto.getContent().length();
        }
        return sum;
    }

    private String brief(String text) {
        if (text == null) {
            return "null";
        }
        String flat = text.replaceAll("\\s+", " ").trim();
        return flat.length() > 300 ? flat.substring(0, 300) + "..." : flat;
    }
}
