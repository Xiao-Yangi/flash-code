package com.xiaoyang.adminapi.config.domain.dto;

import lombok.Data;

@Data
public class DictionaryDataDTO {

    /**
     * 自增主键
     */
    private Long id;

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
