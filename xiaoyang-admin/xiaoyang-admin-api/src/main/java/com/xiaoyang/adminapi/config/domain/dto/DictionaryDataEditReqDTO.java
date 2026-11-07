package com.xiaoyang.adminapi.config.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DictionaryDataEditReqDTO {

    @NotBlank(message = "字典数据键不能为空")
    private String dataKey;

    @NotBlank(message = "字典数据值不能为空")
    private String value;

    private Integer sort;

    private String remark;
}
