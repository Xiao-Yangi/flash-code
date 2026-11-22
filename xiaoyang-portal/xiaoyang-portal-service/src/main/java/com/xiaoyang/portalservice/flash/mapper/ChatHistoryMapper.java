package com.xiaoyang.portalservice.flash.mapper;

import com.xiaoyang.portalservice.flash.domain.dto.ChatHistoryDTO;
import com.xiaoyang.portalservice.flash.domain.dto.request.ChatHistoryListReqDTO;
import com.xiaoyang.portalservice.flash.domain.entity.ChatHistory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 聊天历史记录 Mapper 接口
 * @author xiaoyang
 * @since 2026-11-12
 */
@Mapper
public interface ChatHistoryMapper extends BaseMapper<ChatHistory> {

    List<ChatHistory> selectTopByAppId(@Param("appId") Long appId, @Param("size") int maxMessages);

    Integer selectChatHistoryCount(ChatHistoryListReqDTO chatHistoryListReqDTO);

    List<ChatHistoryDTO> selectChatHistoryPage(ChatHistoryListReqDTO chatHistoryListReqDTO);
}
