package com.xiaoyang.portalservice.flash.config;

import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commonredis.service.RedisService;
import com.xiaoyang.portalservice.flash.domain.dto.ChatHistoryDTO;
import com.xiaoyang.portalservice.flash.domain.entity.ChatHistory;
import com.xiaoyang.portalservice.flash.domain.enums.ChatMsgRole;
import com.xiaoyang.portalservice.flash.mapper.ChatHistoryMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Configuration
public class RedisDbChatMemoryConfig implements ChatMemory {

    @Autowired
    private RedisService redisService;

    @Autowired
    private ChatHistoryMapper chatHistoryMapper;

    @Value("${chat.memory.max-messages:5}")
    private int maxMessages;

    @Value("${chat.memory.ttl:24}")
    private Long ttl;

    @Override
    public void add(String conversationId, List<Message> messages) {
        if (CollectionUtils.isEmpty(messages)) {
            return;
        }
        Long appId = Long.valueOf(conversationId);
        String key = "chat:history:list:" + appId;
        for (Message message : messages) {
            if (message instanceof UserMessage userMessage) {
                // 存储数据库用户消息
                persist(appId, ChatMsgRole.USER_ROLE, userMessage.getText(), key);
                log.info("存储数据库用户消息: {}", key);
            } else if (message instanceof AssistantMessage assistantMessage) {
                // 存储数据库AI消息
                persist(appId, ChatMsgRole.AI_ROLE, assistantMessage.getText(), key);
                log.info("存储数据库AI消息: {}", key);
            }
        }
    }


    /**
     * 根据会话ID获取消息列表
     * @param conversationId
     * @return
     */
    @Override
    public List<Message> get(String conversationId) {
        Long appId = Long.valueOf(conversationId);
        String key = "chat:history:list:" + appId;

        long cacheListSize = redisService.getCacheListSize(key);

        List<ChatHistoryDTO> cacheListByRange = Collections.emptyList();
        if (cacheListSize > 0) {
            // 从Redis中获取消息列表
            cacheListByRange = redisService.getCacheListByRange(key, 0, maxMessages - 1, ChatHistoryDTO.class);
            log.info("从redis中获取消息列表: {}, 长度:{}", cacheListByRange, cacheListByRange.size());
        } else {
            // 从数据库中获取消息列表
            List<ChatHistory> chatHistoryList = chatHistoryMapper.selectTopByAppId(appId, maxMessages);
            log.info("从数据库中获取消息列表: {}, 长度:{}", chatHistoryList, chatHistoryList.size());

            cacheListByRange = BeanCopyUtil.copyListProperties(chatHistoryList, ChatHistoryDTO::new);
            if (!CollectionUtils.isEmpty(cacheListByRange)) {
                // 将消息列表保存到Redis中
                redisService.setCacheList(key, cacheListByRange);
                redisService.expire(key, ttl, TimeUnit.HOURS);
                redisService.trimList(key, maxMessages);
                log.info("将消息列表保存到Redis中: {}, 长度:{}", cacheListByRange, cacheListByRange.size());
            }
        }
        return toAiMessages(cacheListByRange);
    }

    /**
     * 根据会话ID清空消息列表
     * @param conversationId
     */
    @Override
    public void clear(String conversationId) {
        Long appId = Long.valueOf(conversationId);
        String key = "chat:history:list:" + appId;
        redisService.expire(key, 0, TimeUnit.HOURS);
    }

    /**
     * 持久化消息到数据库和Redis
     * @param appId
     * @param userRole
     * @param userMessage
     * @param key
     */
    private void persist(Long appId, ChatMsgRole userRole, String userMessage, String key) {
        ChatHistory chatHistory = new ChatHistory();
        chatHistory.setAppId(appId);
        chatHistory.setMsgRole(userRole.getValue());
        chatHistory.setContent(userMessage);
        chatHistoryMapper.insert(chatHistory);

        // 缓存用户消息
        ChatHistoryDTO chatHistoryDTO = new ChatHistoryDTO();
        BeanCopyUtil.copyProperties(chatHistory, chatHistoryDTO);
        redisService.leftPushForList(key, chatHistoryDTO);
        redisService.expire(key, ttl, TimeUnit.HOURS);
        redisService.trimList(key, maxMessages);
    }

    /**
     * 将消息列表转换为AI消息列表
     * @param cacheListByRange
     * @return
     */
    private List<Message> toAiMessages(List<ChatHistoryDTO> cacheListByRange) {
        if (CollectionUtils.isEmpty(cacheListByRange)) {
            return Collections.emptyList();
        }
        // DB中消息是逆序的 需要先逆序回来
        List<ChatHistoryDTO> ordered = new ArrayList<>(cacheListByRange);
        Collections.reverse(ordered);

        List<Message> messages = new ArrayList<>();
        for (ChatHistoryDTO dto : ordered) {
            if (dto.getMsgRole() == 0) {
                messages.add(new UserMessage(dto.getContent()));
            } else if (dto.getMsgRole() == 1) {
                messages.add(new AssistantMessage(dto.getContent()));
            }
        }
        return messages;
    }
}
