package com.xiaoyang.portalservice.flash.service.impl;

import com.xiaoyang.portalservice.flash.advisor.TokenUsageAdvisor;
import com.xiaoyang.portalservice.flash.domain.dto.RequirementsDTO;
import com.xiaoyang.portalservice.flash.domain.entity.App;
import com.xiaoyang.portalservice.flash.mapper.AppMapper;
import com.xiaoyang.portalservice.flash.service.IRequirementsService;
import com.xiaoyang.portalservice.user.service.IUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class RequirementsServiceImpl implements IRequirementsService {

    @Autowired
    private ChatClient chatClient;

    @Autowired
    private IUserService userService;

    @Autowired
    private AppMapper appMapper;

    @Value("${spring.ai.dashscope.chat.options.model}")
    private String chatModelName;

    /**
     * 根据输入生成应用信息
     * @param input
     * @return
     */
    @Override
    public RequirementsDTO generateRequirements(String input) {
        String systemPrompt = composeSystemPrompt();
        App app = new App();
        Long userId = userService.getLoginUser().getUserId();
        app.setUserId(userId);
        appMapper.insert(app);

        String conversationId = String.valueOf(app.getId());

        // 调用API生成应用需求文档
        String content = chatClient.prompt()
                .system(systemPrompt) // 系统提示词
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param(TokenUsageAdvisor.TAG_APP_ID, app.getId())
                        .param(TokenUsageAdvisor.TAG_USER_ID, userId)
                        .param(TokenUsageAdvisor.TAG_MODEL, chatModelName))
                .user(input) // 用户输入提示词
                .call() // 调用API
                .content();// 获取回复内容

        Map<String, String> parsedInfo = parseAppInfo(content);
        // 获取应用名称和应用描述信息
        String appName = parsedInfo.get("appName");
        String appDesc = parsedInfo.get("appDesc");

        // 存储数据库
        app.setAppName(appName);
        app.setAppDesc(appDesc);
        app.setAppDoc(content);
        appMapper.updateById(app);

        // 构建返回结果
        RequirementsDTO requirementsDTO = new RequirementsDTO();
        requirementsDTO.setAppId(app.getId());
        requirementsDTO.setContent(app.getAppDoc());

        return requirementsDTO;
    }

    /**
     * 系统提示词
     * @return
     */
    private String composeSystemPrompt() {
        return String.join("\n",
                "你是资深产品经理。根据用户提供的需求,生成正式且简洁的应用需求文档.请使用 Markdown 严格排版，采用如下结构与编号：",
                "# 应用需求文档",
                "## 1. 应用名称",
                "## 2. 应用描述",
                "## 3. 应用核心功能",
                "核心功能采用 3.1、3.2… 的编号格式分点呈现；若用户已明确输入核心功能，完全以用户输入内容为准；若用户未提及核心功能，结合用户输入内容生成不超过两个极简功能，所有功能均为列表类功能，所有功能均独立实现，不依赖任何第三方服务。需求文档中不提及任何第三方服务或平台。",
                "注意：仅输出符合以上要求的需求文档正文，不要任何的附加说明或多余内容");
    }

    /**
     * 解析应用信息(应用名 应用描述)
     * @param content
     * @return
     */
    private Map<String, String> parseAppInfo(String content) {
        Map<String, String> info = new HashMap<>();
        if (content == null || content.isBlank()) {
            return info;
        }
        info.put("appName", extractSection(content, "应用名称"));
        info.put("appDesc", extractSection(content, "应用描述"));
        return info;
    }

    /**
     * 提取 Markdown 中指定标题下的正文内容，截止到下一个标题行或文档末尾
     *
     * @param content Markdown 文档
     * @param title   标题关键字，如 "应用名称"、"应用描述"
     * @return 标题下的正文，未找到时返回空字符串
     */
    private String extractSection(String content, String title) {
        String[] lines = content.split("\\r?\\n");
        StringBuilder body = new StringBuilder();
        boolean inSection = false;
        for (String line : lines) {
            String trimmed = line.trim();
            if (inSection) {
                // 遇到下一个标题则结束当前段落
                if (isHeading(trimmed)) {
                    break;
                }
                if (!trimmed.isEmpty()) {
                    if (body.length() > 0) {
                        body.append('\n');
                    }
                    body.append(trimmed);
                }
            } else if (isHeading(trimmed) && trimmed.contains(title)) {
                inSection = true;
            }
        }
        return body.toString().trim();
    }

    /**
     * 判断是否为 Markdown 标题行（# 开头）
     */
    private boolean isHeading(String line) {
        return line.matches("^#{1,6}\\s+.*");
    }
}
