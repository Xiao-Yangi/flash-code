package com.xiaoyang.adminapi.map.domain.dto;

import com.xiaoyang.commondomain.domain.dto.BasePageReqDTO;
import lombok.Data;
import jakarta.validation.constraints.NotNull;

/**
 * 地点搜索请求DTO
 */
@Data
public class PlaceSearchReqDTO extends BasePageReqDTO {

    // 请求的关键字
    @NotNull(message = "请求关键字不允许为空")
    private String keyword;

    // 请求区域ID
    @NotNull(message = "请求区域ID不能为空")
    private Long id;
}
