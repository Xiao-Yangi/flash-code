package com.xiaoyang.portalservice.flash.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoyang.commoncore.domain.entity.BaseDO;
import com.xiaoyang.portalservice.flash.service.IAppGenerationService;
import lombok.Data;

import java.io.Serializable;

/**
 * 应用信息表
 * @author xiaoyang
 * @since 2026-11-07
 */
@Data
@TableName("app")
public class App extends BaseDO implements Serializable {

    /**
     * 所属用户主键ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 应用名称
     */
    @TableField("app_name")
    private String appName;

    /**
     * 应用描述
     */
    @TableField("app_desc")
    private String appDesc;

    /**
     * 应用需求文档
     */
    @TableField("app_doc")
    private String appDoc;

    /**
     * 应用类型：0=html，1=vue3，2=vue3_spring
     */
    @TableField("app_type")
    private Integer appType;

    /**
     * 预览地址
     */
    @TableField("preview_url")
    private String previewUrl;

    /**
     * 应用封面
     */
    @TableField("app_screenshot")
    private String appScreenshot;

    /**
     * 部署状态： 0=未部署  1=已部署
     */
    @TableField("deploy_status")
    private Integer deployStatus;

    /**
     * 部署地址
     */
    @TableField("app_url")
    private String appUrl;
}
