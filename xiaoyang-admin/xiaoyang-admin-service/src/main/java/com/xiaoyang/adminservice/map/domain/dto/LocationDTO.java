package com.xiaoyang.adminservice.map.domain.dto;

import lombok.Data;

/**
 * 经纬度位置信息
 */
@Data
public class LocationDTO {

    // 纬度
    private Double lat;

    // 经度
    private Double lng;

    /**
     * 格式化经纬度
     * @return
     */
    public String formatInfo() {
        return lat + "," + lng;
    }
}
