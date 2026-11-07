package com.xiaoyang.adminapi.config.domain.dto;

import com.xiaoyang.commondomain.domain.dto.BasePageReqDTO;
import lombok.Data;

@Data
public class ArgumentListReqDTO extends BasePageReqDTO {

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
