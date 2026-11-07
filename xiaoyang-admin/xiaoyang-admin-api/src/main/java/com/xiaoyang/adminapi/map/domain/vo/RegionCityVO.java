package com.xiaoyang.adminapi.map.domain.vo;

import lombok.Data;

@Data
public class RegionCityVO {

    // 城市id
    private Long id;

    // 城市名称
    private String name;

    // 城市全称
    private String fullName;
}
