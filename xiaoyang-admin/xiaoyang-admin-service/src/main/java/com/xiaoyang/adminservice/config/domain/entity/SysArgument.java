package com.xiaoyang.adminservice.config.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;

import com.xiaoyang.commoncore.domain.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 系统参数实体
 * @author xiaoyang
 * @since 2026-08-24
 */
@Data
@TableName("sys_argument")
public class SysArgument extends BaseDO {

    /**
     * 参数名称
     */
    private String name;

    /**
     * 参数键名
     */
    private String configKey;

    /**
     * 参数键值
     */
    private String value;

    /**
     * 备注
     */
    private String remark;
}
