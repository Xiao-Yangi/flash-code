package com.xiaoyang.adminservice.map.domain.dto;

import lombok.Data;

import java.util.List;

@Data
public class PoiListDTO extends QQMapBaseResponseDTO {

    // 本次查询结果数量
    private Integer count;

    // 检索结果列表
    private List<PoiDTO> data;
}
