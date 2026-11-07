package com.xiaoyang.adminapi.config.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DictionaryDataAddReqDTO {

    /**
     * 字典类型主键
     */
    @NotBlank(message = "字典类型主键不能为空")
    private String typeKey;

    /**
     * 字典数据主键
     */
    @NotBlank(message = "字典数据主键不能为空")
    private String dataKey;

    /**
     * 字典数据
     */
    @NotBlank(message = "字典数据不能为空")
    private String value;

    /**
     * 数据排序
     */
    private Integer sort;

    /**
     * 备注
     */
    private String remark;
}
