package com.xiaoyang.adminapi.map.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LocationReqDTO {

    // 纬度
    @NotNull(message = "纬度不能为空")
    private Double lat;

    // 经度
    @NotNull(message = "经度不能为空")
    private Double lng;

    /**
     * 格式化经纬度信息
     * @return
     */
    public String formatInfo() {
        return lng + "," + lat;
    }
}
