package com.xiaoyang.portalservice.flash.service.impl;

import com.xiaoyang.portalservice.flash.service.IChatHistoryService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 聊天历史记录 服务实现类
 * @author xiaoyang
 * @since 2026-11-12
 */
@Service
public class ChatHistoryServiceImpl implements IChatHistoryService {

    @Autowired
    private ChatClient chatClient;

    @Override
    public String test(String input, String id) {
        return chatClient.prompt()
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, id))
                .user(input)
                .call()
                .content();
    }
}
