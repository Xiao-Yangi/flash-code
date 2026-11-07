package com.xiaoyang.adminservice.config.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.xiaoyang.commoncore.domain.entity.BaseDO;
import lombok.Getter;
import lombok.Setter;


/**
 * 字典数据表
 * @author xiaoyang
 * @since 2026-08-24
 */
@Getter
@Setter
@TableName("sys_dictionary_data")
public class SysDictionaryData extends BaseDO {

    /**
     * 字典类型键
     */
    private String typeKey;

    /**
     * 字典数据键
     */
    private String dataKey;

    /**
     * 字典数据值
     */
    private String value;

    /**
     * 备注
     */
    private String remark;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 字典数据状态 1正常 0停用
     */
    private Integer status;
}
