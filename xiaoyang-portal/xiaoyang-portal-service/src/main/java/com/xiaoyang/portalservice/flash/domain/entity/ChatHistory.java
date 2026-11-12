package com.xiaoyang.portalservice.flash.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoyang.commoncore.domain.entity.BaseDO;
import lombok.Data;

/**
 * 聊天历史记录
 * @author xiaoyang
 * @since 2026-11-12
 */
@Data
@TableName("chat_history")
public class ChatHistory extends BaseDO {

    /**
     * 应用ID
     */
    @TableField("app_id")
    private Long appId;

    /**
     * 消息角色：0=用户，1=AI助手
     */
    @TableField("msg_role")
    private Integer msgRole;

    /**
     * 消息内容
     */
    @TableField("content")
    private String content;
}
