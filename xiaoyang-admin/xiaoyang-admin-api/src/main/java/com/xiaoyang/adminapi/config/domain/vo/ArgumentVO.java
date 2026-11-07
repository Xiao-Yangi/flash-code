package com.xiaoyang.adminapi.config.domain.vo;

import lombok.Data;

@Data
public class ArgumentVO {

    /**
     * 自增主键
     */
    private Long id;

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
