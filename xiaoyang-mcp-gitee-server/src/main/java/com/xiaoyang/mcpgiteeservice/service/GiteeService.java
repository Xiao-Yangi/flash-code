package com.xiaoyang.mcpgiteeservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyang.mcpgiteeservice.config.GiteeConfig;
import com.xiaoyang.mcpgiteeservice.domain.dto.FileInfoDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.FormBody;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.apache.commons.lang3.StringUtils;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class GiteeService {

    @Autowired
    private GiteeConfig giteeConfig;

    private final OkHttpClient okHttpClient = new OkHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();


    @Tool(description = "批量提交文件到仓库")
    public String commitFile(
            @ToolParam(description = "仓库所有者用户名") String owner,
            @ToolParam(description = "仓库名称") String repo,
            @ToolParam(description = "目标分支") String branch,
            @ToolParam(description = "提交信息") String message,
            @ToolParam(description = "文件列表") List<FileInfoDTO> files
    ) {
        if (files == null || files.isEmpty()) {
            return "文件列表为空，无需提交";
        }
        int success = 0;
        List<String> details = new ArrayList<>();
        for (FileInfoDTO file : files) {
            String filePath = file == null ? null : file.getFilePath();
            try {
                validateFile(file);
                boolean updated = commitSingleFile(owner, repo, branch, message, file);
                success++;
                details.add((updated ? "[更新] " : "[新建] ") + filePath);
            } catch (Exception e) {
                log.error("提交文件到 Gitee 失败，path={}", filePath, e);
                details.add("[失败] " + filePath + ": " + e.getMessage());
            }
        }
        return String.format("提交完成，共 %d 个文件，成功 %d 个，失败 %d 个。\n%s",
                files.size(), success, files.size() - success, String.join("\n", details));
    }

    @Tool(description = "从仓库拉取用户代码")
    public String pullUserAppCode(
            @ToolParam(description = "仓库所有者用户名") String owner,
            @ToolParam(description = "仓库名称") String repo,
            @ToolParam(description = "目标分支") String branch,
            @ToolParam(description = "应用 ID，对应仓库中的目录") String appId,
            @ToolParam(description = "本地目标目录，用于落地用户代码") String targetDir
    ) {
        if (StringUtils.isBlank(appId)) {
            return "应用 ID 不能为空";
        }
        // 仓库中的应用目录，统一去掉首尾斜杠，例如 1000001
        String appDir = StringUtils.removeEnd(StringUtils.removeStart(appId.trim(), "/"), "/");
        Path targetRoot = Paths.get(targetDir).toAbsolutePath().normalize();
        List<String> successFiles = new ArrayList<>();
        List<String> failedFiles = new ArrayList<>();
        try {
            Files.createDirectories(targetRoot);
            pullDirectory(owner, repo, branch, appDir, appDir, targetRoot, successFiles, failedFiles);
        } catch (Exception e) {
            log.error("从 Gitee 拉取用户代码失败，appId={}", appDir, e);
            return "拉取失败: " + e.getMessage();
        }
        StringBuilder result = new StringBuilder()
                .append("拉取完成，成功 ").append(successFiles.size())
                .append(" 个文件，失败 ").append(failedFiles.size())
                .append(" 个，本地目录: ").append(targetRoot);
        if (!failedFiles.isEmpty()) {
            result.append("\n失败明细:\n").append(String.join("\n", failedFiles));
        }
        return result.toString();
    }

    /**
     * 提交单个文件：已存在则 PUT 更新（需要 sha），不存在则 POST 新建。
     *
     * @return true 表示更新已有文件，false 表示新建
     */
    private boolean commitSingleFile(String owner, String repo, String branch, String message, FileInfoDTO file) throws IOException {
        String sha = fetchFileSha(owner, repo, file.getFilePath(), branch);
        String encodedContent = Base64.getEncoder().encodeToString(file.getContent().getBytes(StandardCharsets.UTF_8));

        FormBody.Builder formBuilder = new FormBody.Builder()
                .add("access_token", giteeConfig.getAccessToken())
                .add("content", encodedContent)
                .add("message", message);
        if (StringUtils.isNotBlank(branch)) {
            formBuilder.add("branch", branch);
        }
        Request.Builder requestBuilder = new Request.Builder()
                .url(contentsUrl(owner, repo, file.getFilePath(), null));
        if (sha != null) {
            formBuilder.add("sha", sha);
            requestBuilder.put(formBuilder.build());
        } else {
            requestBuilder.post(formBuilder.build());
        }
        executeForJson(requestBuilder.build(), "提交文件 " + file.getFilePath());
        return sha != null;
    }

    /**
     * 查询文件当前 sha，文件不存在时返回 null（Gitee 返回 404）。
     */
    private String fetchFileSha(String owner, String repo, String path, String ref) throws IOException {
        Request request = new Request.Builder().url(contentsUrl(owner, repo, path, ref)).get().build();
        try (Response response = okHttpClient.newCall(request).execute()) {
            if (response.code() == 404) {
                return null;
            }
            String body = readBody(response);
            if (!response.isSuccessful()) {
                throw new IOException("查询文件是否存在失败，HTTP " + response.code() + "，响应: " + StringUtils.abbreviate(body, 300));
            }
            JsonNode node = objectMapper.readTree(body);
            return node.hasNonNull("sha") ? node.get("sha").asText() : null;
        }
    }

    /**
     * 递归拉取目录内容，appDir 用于把仓库路径换算成目标目录下的相对路径。
     */
    private void pullDirectory(String owner, String repo, String branch, String repoPath, String appDir,
                               Path targetRoot, List<String> successFiles, List<String> failedFiles) throws IOException {
        JsonNode node = executeForJson(new Request.Builder().url(contentsUrl(owner, repo, repoPath, branch)).get().build(),
                "获取仓库内容 " + repoPath);
        if (node.isArray()) {
            for (JsonNode item : node) {
                String type = item.path("type").asText();
                String itemPath = item.path("path").asText();
                if ("dir".equals(type)) {
                    pullDirectory(owner, repo, branch, itemPath, appDir, targetRoot, successFiles, failedFiles);
                } else if ("file".equals(type)) {
                    pullFile(owner, repo, branch, itemPath, appDir, targetRoot, successFiles, failedFiles);
                }
            }
        } else if (node.isObject() && "file".equals(node.path("type").asText())) {
            pullFile(owner, repo, branch, node.path("path").asText(), appDir, targetRoot, successFiles, failedFiles);
        }
    }

    private void pullFile(String owner, String repo, String branch, String repoPath, String appDir,
                          Path targetRoot, List<String> successFiles, List<String> failedFiles) {
        String relativePath = toRelativePath(repoPath, appDir);
        try {
            byte[] data = fetchFileContent(owner, repo, repoPath, branch);
            Path target = targetRoot.resolve(relativePath).normalize();
            if (!target.startsWith(targetRoot)) {
                throw new IOException("非法文件路径: " + relativePath);
            }
            if (target.getParent() != null) {
                Files.createDirectories(target.getParent());
            }
            Files.write(target, data);
            successFiles.add(relativePath);
        } catch (Exception e) {
            log.error("拉取文件失败，path={}", repoPath, e);
            failedFiles.add(repoPath + ": " + e.getMessage());
        }
    }

    /**
     * 读取单个文件内容：优先取 contents 接口返回的 base64，内容为空时回退 download_url。
     */
    private byte[] fetchFileContent(String owner, String repo, String repoPath, String branch) throws IOException {
        JsonNode fileNode = executeForJson(new Request.Builder().url(contentsUrl(owner, repo, repoPath, branch)).get().build(),
                "获取文件内容 " + repoPath);
        String content = fileNode.path("content").asText("");
        if (StringUtils.isNotBlank(content)) {
            // base64 内容中可能带换行，使用 MIME 解码器
            return Base64.getMimeDecoder().decode(content);
        }
        String downloadUrl = fileNode.path("download_url").asText("");
        if (StringUtils.isNotBlank(downloadUrl)) {
            HttpUrl url = HttpUrl.parse(downloadUrl);
            if (url != null) {
                Request request = new Request.Builder()
                        .url(url.newBuilder().addQueryParameter("access_token", giteeConfig.getAccessToken()).build())
                        .get().build();
                try (Response response = okHttpClient.newCall(request).execute()) {
                    if (!response.isSuccessful()) {
                        throw new IOException("下载文件失败，HTTP " + response.code());
                    }
                    ResponseBody body = response.body();
                    return body == null ? new byte[0] : body.bytes();
                }
            }
        }
        throw new IOException("未获取到文件内容: " + repoPath);
    }

    private String toRelativePath(String repoPath, String appDir) {
        if (repoPath.startsWith(appDir + "/")) {
            return repoPath.substring(appDir.length() + 1);
        }
        return repoPath;
    }

    private void validateFile(FileInfoDTO file) {
        if (file == null || StringUtils.isBlank(file.getFilePath())) {
            throw new IllegalArgumentException("文件路径不能为空");
        }
        if (file.getFilePath().contains("..")) {
            throw new IllegalArgumentException("文件路径非法: " + file.getFilePath());
        }
        if (file.getContent() == null) {
            throw new IllegalArgumentException("文件内容不能为空: " + file.getFilePath());
        }
    }

    /**
     * 构造 contents 接口地址。要求 gitee.api-base-url 配置为 https://gitee.com/api/v5。
     */
    private HttpUrl contentsUrl(String owner, String repo, String path, String ref) {
        HttpUrl base = HttpUrl.parse(giteeConfig.getApiBaseUrl());
        if (base == null) {
            throw new IllegalStateException("gitee.api-base-url 配置不正确");
        }
        HttpUrl.Builder builder = base.newBuilder()
                .addPathSegment("repos")
                .addPathSegment(owner)
                .addPathSegment(repo)
                .addPathSegment("contents");
        if (StringUtils.isNotBlank(path)) {
            builder.addPathSegments(StringUtils.removeStart(path, "/"));
        }
        builder.addQueryParameter("access_token", giteeConfig.getAccessToken());
        if (StringUtils.isNotBlank(ref)) {
            builder.addQueryParameter("ref", ref);
        }
        return builder.build();
    }

    private JsonNode executeForJson(Request request, String action) throws IOException {
        try (Response response = okHttpClient.newCall(request).execute()) {
            String body = readBody(response);
            if (!response.isSuccessful()) {
                throw new IOException(action + " 失败，HTTP " + response.code() + "，响应: " + StringUtils.abbreviate(body, 300));
            }
            return objectMapper.readTree(body);
        }
    }

    private String readBody(Response response) throws IOException {
        ResponseBody body = response.body();
        return body == null ? "" : body.string();
    }
}
