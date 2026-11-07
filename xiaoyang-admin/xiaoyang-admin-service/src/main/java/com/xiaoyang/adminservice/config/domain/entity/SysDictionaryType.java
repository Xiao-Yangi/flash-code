package com.xiaoyang.adminservice.config.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.xiaoyang.commoncore.domain.entity.BaseDO;
import lombok.Getter;
import lombok.Setter;

/**
 * 字典类型表
 * @author xiaoyang
 * @since 2026-08-23
 */
@Getter
@Setter
@TableName("sys_dictionary_type")
public class SysDictionaryType extends BaseDO {

    /**
     * 字典类型键
     */
    private String typeKey;

    /**
     * 字典类型值
     */
    private String value;

    /**
     * 备注
     */
    private String remark;

    /**
     * 字典类型状态 1正常 0停用
     */
    private Integer status;
}
