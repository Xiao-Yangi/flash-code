package com.xiaoyang.adminapi.config.domain.vo;

import lombok.Data;

@Data
public class DictionaryTypeVO {

    // 字典类型ID
    private Long id;

    // 字典类型键
    private String typeKey;

    // 字典类型值
    private String value;

    // 字典类型备注
    private String remark;

    // 字典类型状态
    private Integer status;
}
