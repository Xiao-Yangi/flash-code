package com.xiaoyang.adminservice.map.service;

import com.xiaoyang.adminapi.map.domain.dto.LocationReqDTO;
import com.xiaoyang.adminapi.map.domain.dto.PlaceSearchReqDTO;
import com.xiaoyang.adminservice.map.domain.dto.RegionCityDTO;
import com.xiaoyang.adminservice.map.domain.dto.RegionDTO;
import com.xiaoyang.adminservice.map.domain.dto.SearchPoiDTO;
import com.xiaoyang.commoncore.domain.dto.BasePageDTO;

import java.util.List;
import java.util.Map;

public interface IMapService {

    List<RegionDTO> getReginList();

    Map<String, List<RegionDTO>> getCityPyList();

    List<RegionDTO> regionChildren(Long parentId);

    List<RegionDTO> getHotCityList();

    BasePageDTO<SearchPoiDTO> searchSuggestOnMap(PlaceSearchReqDTO placeSearchDTO);

    RegionCityDTO locateCityByLocation(LocationReqDTO location);
}
