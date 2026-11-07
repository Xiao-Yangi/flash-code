package com.xiaoyang.adminservice.map.service;

import com.xiaoyang.adminservice.map.domain.dto.GeoResultDTO;
import com.xiaoyang.adminservice.map.domain.dto.LocationDTO;
import com.xiaoyang.adminservice.map.domain.dto.PoiListDTO;
import com.xiaoyang.adminservice.map.domain.dto.SuggestSearchDTO;

public interface IQQMapProvider {

    /**
     * 根据关键字搜索地点
     * @param suggestSearchDTO
     * @return
     */
    PoiListDTO searchPoiList(SuggestSearchDTO suggestSearchDTO);

    /**
     * 根据经纬度获取区划信息
     * @param locationDTO
     * @return
     */
    GeoResultDTO getQQMapDistrictByLonLat(LocationDTO locationDTO);
}
