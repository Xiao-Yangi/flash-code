package com.xiaoyang.portalservice.flash.config;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.xiaoyang.portalservice.flash.advisor.TokenUsageAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ChatClientConfig {

    @Bean("chatClient")
    public ChatClient chatClient(ChatModel chatModel,
                                 RedisDbChatMemoryConfig chatMemory,
                                 List<ToolCallbackProvider> toolCallbackProviders,
                                 TokenUsageAdvisor tokenUsageAdvisor,
                                 @Value("${app.generate.max-token:8192}") Integer maxToken) {
        MessageChatMemoryAdvisor memoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
        ChatClient.Builder builder = ChatClient.builder(chatModel)
                .defaultAdvisors(memoryAdvisor, new SimpleLoggerAdvisor(), tokenUsageAdvisor)
                .defaultOptions(
                        DashScopeChatOptions.builder()
                                .withMultiModel(true)
                                .withMaxToken(maxToken)
                                .withTopP(0.7)
                                .withEnableThinking(false)
                                .build()
                );
        // 添加工具提供者
        for (ToolCallbackProvider toolCallbackProvider : toolCallbackProviders) {
            builder.defaultToolCallbacks(toolCallbackProvider);
        }
        return builder.build();
    }

    /**
     * 代码提交专用客户端。
     * <p>
     * 与 {@link #chatClient} 的差异：
     * 1. 不挂 ChatMemory：提交源码的提示词体积大，不能进对话记忆；
     * 2. 显式放大输出上限：工具参数要回吐源码，默认 max_tokens 会把 JSON 截断；
     * 3. 温度调低：需要原样搬运代码，不希望模型"发挥"；
     * 4. 不挂 SimpleLoggerAdvisor：避免整份源码进日志。
     */
    @Bean("giteeCommitChatClient")
    public ChatClient giteeCommitChatClient(ChatModel chatModel,
                                            List<ToolCallbackProvider> toolCallbackProviders,
                                            @Value("${gitee.commit.max-token:8192}") Integer maxToken) {
        ChatClient.Builder builder = ChatClient.builder(chatModel)
                .defaultOptions(
                        DashScopeChatOptions.builder()
                                .withMultiModel(true)
                                .withMaxToken(maxToken)
                                .withTemperature(0.1)
                                .withTopP(0.7)
                                .withEnableThinking(false)
                                .build()
                );
        for (ToolCallbackProvider toolCallbackProvider : toolCallbackProviders) {
            builder.defaultToolCallbacks(toolCallbackProvider);
        }
        return builder.build();
    }
}
