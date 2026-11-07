package com.xiaoyang.adminapi.map.domain.vo;

import lombok.Data;

/**
 * 搜索地点VO
 */
@Data
public class SearchPoiVO {

    // 地点名称
    private String title;

    // 地点地址
    private String address;

    // 经度
    private Double longitude;

    // 纬度
    private Double latitude;
}
