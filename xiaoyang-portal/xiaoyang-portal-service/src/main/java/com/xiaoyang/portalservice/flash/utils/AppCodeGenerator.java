package com.xiaoyang.portalservice.flash.utils;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatResponse;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 两阶段代码生成：先把文件清单规划出来，再分批生成内容。
 * <p>
 * 单次生成整站代码必然撞模型输出上限（表现为 backend/ 目录丢失、router 引用的组件没生成），
 * 拆成"清单 + 小批内容"后，单次输出被压到几千字符，截断概率大幅下降。
 */
@Slf4j
public class AppCodeGenerator {

    /** 清单里的文件行：FILE: path 或 - path */
    private static final Pattern FILE_LINE_PATTERN = Pattern.compile(
            "(?m)^\\s*(?:FILE\\s*:\\s*|[-*]\\s+)([^\\s`'\"()]+\\.[A-Za-z0-9]+)\\s*$");

    /** 兜底：正文里出现 FILE: xxx 的任意位置 */
    private static final Pattern FILE_INLINE_PATTERN = Pattern.compile("FILE\\s*:\\s*([^\\s`'\"()]+\\.[A-Za-z0-9]+)");

    /** 计划阶段允许输出的最大文件数，防止模型列清单就写疯 */
    private static final int MAX_PLAN_FILES = 60;

    @Data
    public static class Plan {
        private Integer appType;
        private List<String> files = new ArrayList<>();

        public boolean valid() {
            return appType != null && !files.isEmpty();
        }
    }

    /**
     * 第一阶段：只规划文件清单，不写代码。
     */
    public static Plan plan(ChatClient chatClient, Long appId, String appDoc) {
        String system = String.join("\n",
                "你是资深全栈架构师。本轮只做方案规划，绝对不要输出任何代码。",
                "输出要求：",
                "1. 第一行输出应用类型：APP_TYPE=HTML 或 APP_TYPE=VUE3 或 APP_TYPE=VUE3_SPRING。",
                "2. 之后逐行输出文件清单，每行格式：FILE: <相对路径>。",
                "3. 清单要完整覆盖可运行工程所需的全部文件：",
                "   - HTML：仅 index.html。",
                "   - VUE3：package.json、vite.config.js、index.html、src/main.js、src/App.vue、src/router/index.js、各页面组件等。",
                "   - VUE3_SPRING：frontend/ 与 backend/ 两套；backend 至少含 pom.xml、启动类、Controller，"
                        + "frontend 请求路径带 /" + appId + "/api 前缀。",
                "4. 不要输出解释、不要输出代码块、不要省略文件。"
        );
        String user = String.join("\n",
                "【用户需求文档】",
                appDoc,
                "【输出要求】先 APP_TYPE，再逐行 FILE: 清单，不要其它内容。"
        );

        String output = chatClient.prompt()
                .system(system)
                .user(user)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, appId + ":plan"))
                .call()
                .content();

        Plan plan = new Plan();
        if (output == null || output.isBlank()) {
            return plan;
        }
        plan.setAppType(ModelOutputParser.parse(output).getAppType());
        plan.setFiles(parseFileList(output));
        log.info("appId={} 规划结果: type={}, files={}", appId, plan.getAppType(), plan.getFiles());
        return plan;
    }

    /**
     * 第二阶段：只生成本批文件的内容。
     *
     * @return 路径 -> 内容（只包含本批成功解析出的文件）
     */
    public static Map<String, String> generateBatch(ChatClient chatClient, Long appId, String appDoc,
                                                    Integer appType, List<String> allFiles, List<String> batch,
                                                    int round) {
        String system = String.join("\n",
                "你是资深全栈工程师。本轮只输出指定文件的完整内容，不要输出其它文件。",
                "输出格式（必须严格遵守，解析器依赖它）：",
                "FILE: <相对路径>",
                "```<language>",
                "<完整文件内容>",
                "```",
                "禁止省略、禁止占位符、禁止 `// ...`、禁止只输出片段。"
        );

        StringBuilder manifest = new StringBuilder();
        for (String path : allFiles) {
            manifest.append("FILE: ").append(path).append("\n");
        }
        StringBuilder targets = new StringBuilder();
        for (String path : batch) {
            targets.append("FILE: ").append(path).append("\n");
        }

        String user = String.join("\n",
                "【用户需求文档】",
                truncate(appDoc, 3000),
                "【完整文件清单（仅作全局参考，本轮不要输出它们）】",
                manifest.toString(),
                "【本轮需要生成的文件（共 " + batch.size() + " 个，只输出这些）】",
                targets.toString(),
                "【约束】应用类型=" + appType + "；Vue 组件用 <script setup>；"
                        + "后端接口统一 /api 前缀；不要新增清单外文件。"
        );

        ChatResponse response = chatClient.prompt()
                .system(system)
                .user(user)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, appId + ":code:" + round))
                .call()
                .chatResponse();

        String output = response == null || response.getResult() == null
                ? null : response.getResult().getOutput().getText();
        String finishReason = response == null || response.getResult() == null
                ? null : response.getResult().getMetadata().getFinishReason();

        if (finishReason != null && finishReason.toLowerCase().contains("length")) {
            log.warn("appId={} 第 {} 轮输出命中长度上限, batch={}", appId, round, batch);
        }
        if (output == null || output.isBlank()) {
            return Map.of();
        }

        Map<String, String> parsed = ModelOutputParser.parse(output).getFiles();
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : parsed.entrySet()) {
            String path = normalize(entry.getKey());
            if (batch.contains(path)) {
                result.put(path, entry.getValue());
            } else {
                log.debug("丢弃清单外或非本批文件: {}", entry.getKey());
            }
        }
        log.info("appId={} 第 {} 轮请求 {} 个文件, 解析出 {} 个, finishReason={}",
                appId, round, batch.size(), result.size(), finishReason);
        return result;
    }

    /**
     * 解析文件清单。
     */
    static List<String> parseFileList(String output) {
        Set<String> paths = new LinkedHashSet<>();
        Matcher lineMatcher = FILE_LINE_PATTERN.matcher(output);
        while (lineMatcher.find() && paths.size() < MAX_PLAN_FILES) {
            paths.add(normalize(lineMatcher.group(1)));
        }
        if (paths.isEmpty()) {
            Matcher inlineMatcher = FILE_INLINE_PATTERN.matcher(output);
            while (inlineMatcher.find() && paths.size() < MAX_PLAN_FILES) {
                paths.add(normalize(inlineMatcher.group(1)));
            }
        }
        return new ArrayList<>(paths);
    }

    /**
     * 统一路径写法：去引号、去反引号、去首部 ./ 与 /、统一分隔符。
     */
    static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String path = raw.trim().replace('\\', '/');
        while (path.startsWith("./")) {
            path = path.substring(2);
        }
        while (path.startsWith("/")) {
            path = path.substring(1);
        }
        if (path.length() > 1 && path.endsWith("`")) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }

    private static String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max);
    }
}
