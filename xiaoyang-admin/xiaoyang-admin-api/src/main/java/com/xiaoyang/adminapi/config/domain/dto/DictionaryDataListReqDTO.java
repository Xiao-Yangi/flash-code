package com.xiaoyang.adminapi.config.domain.dto;

import com.xiaoyang.commondomain.domain.dto.BasePageReqDTO;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DictionaryDataListReqDTO extends BasePageReqDTO {

    @NotBlank(message = "字典类型业务主键不能为空")
    private String typeKey;

    private String value;
}
