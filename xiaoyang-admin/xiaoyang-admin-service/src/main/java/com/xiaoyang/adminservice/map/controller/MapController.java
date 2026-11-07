package com.xiaoyang.adminservice.map.controller;

import com.xiaoyang.adminapi.map.domain.dto.LocationReqDTO;
import com.xiaoyang.adminapi.map.domain.dto.PlaceSearchReqDTO;
import com.xiaoyang.adminapi.map.domain.vo.RegionCityVO;
import com.xiaoyang.adminapi.map.domain.vo.RegionVO;
import com.xiaoyang.adminapi.map.domain.vo.SearchPoiVO;
import com.xiaoyang.adminapi.map.feign.MapFeignClient;
import com.xiaoyang.adminservice.map.domain.dto.RegionCityDTO;
import com.xiaoyang.adminservice.map.domain.dto.RegionDTO;
import com.xiaoyang.adminservice.map.domain.dto.SearchPoiDTO;
import com.xiaoyang.adminservice.map.service.IMapService;
import com.xiaoyang.commoncore.domain.dto.BasePageDTO;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.commondomain.domain.dto.BasePageReqDTO;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 地图服务相关接口
 */
@Slf4j
@RestController
public class MapController implements MapFeignClient {

    @Autowired
    private IMapService mapService;

    /**
     * 获取区域列表
     * url: /admin/map/city_list
     * @return
     */
    @Override
    public R<List<RegionVO>> getRegionList() {
        List<RegionDTO> reginList = mapService.getReginList();
        List<RegionVO> regionVOList = BeanCopyUtil.copyListProperties(reginList, RegionVO::new);
        return R.ok(regionVOList);
    }

    /**
     * 按照A-Z归类的城市列表信息
     * url: /admin/map/city_pinyin_list
     * @return
     */
    @Override
    public R<Map<String, List<RegionVO>>> getCityPyList() {

        Map<String, List<RegionVO>> result = new LinkedHashMap<>();
        Map<String, List<RegionDTO>> cityPyList = mapService.getCityPyList();
        for (Map.Entry<String, List<RegionDTO>> entry : cityPyList.entrySet()) {
            result.put(entry.getKey(), BeanCopyUtil.copyListProperties(entry.getValue(), RegionVO::new));
        }

        return R.ok(result);
    }

    /**
     * 下级区划查询
     * @param parentId
     * @return
     */
    @Override
    public R<List<RegionVO>> regionChildren(Long parentId) {
        List<RegionDTO> regionDTOList = mapService.regionChildren(parentId);
        List<RegionVO> result = BeanCopyUtil.copyListProperties(regionDTOList, RegionVO::new);
        return R.ok(result);
    }

    /**
     * 获取热⻔城市
     * url: /admin/map/city_hot_list
     * @return
     */
    @Override
    public R<List<RegionVO>> getHotCityList() {
        List<RegionDTO> hotCityList = mapService.getHotCityList();
        List<RegionVO> result = BeanCopyUtil.copyListProperties(hotCityList, RegionVO::new);
        return R.ok(result);
    }

    /**
     * 搜索区域
     * @param placeSearchDTO
     * @return
     */
    @Override
    public R<BasePageVO<SearchPoiVO>> searchSuggestOnMap(PlaceSearchReqDTO placeSearchDTO) {
        BasePageDTO<SearchPoiDTO> searchPoiDTOBasePageDTO = mapService.searchSuggestOnMap(placeSearchDTO);
        BasePageVO<SearchPoiVO> result = new BasePageVO<>();
        BeanCopyUtil.copyProperties(searchPoiDTOBasePageDTO, result);
        return R.ok(result);
    }

    /**
     * 根据经纬度获取城市信息
     * @param location
     * @return
     */
    @Override
    public R<RegionCityVO> locateCityByLocation(LocationReqDTO location) {
        RegionCityDTO regionCityDTO = mapService.locateCityByLocation(location);
        RegionCityVO result = new RegionCityVO();
        BeanCopyUtil.copyProperties(regionCityDTO, result);
        return R.ok(result);
    }
}
