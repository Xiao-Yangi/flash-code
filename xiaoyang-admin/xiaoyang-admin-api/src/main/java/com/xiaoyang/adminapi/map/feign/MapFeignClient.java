package com.xiaoyang.adminapi.map.feign;

import com.xiaoyang.adminapi.map.domain.dto.LocationReqDTO;
import com.xiaoyang.adminapi.map.domain.dto.PlaceSearchReqDTO;
import com.xiaoyang.adminapi.map.domain.vo.RegionCityVO;
import com.xiaoyang.adminapi.map.domain.vo.RegionVO;
import com.xiaoyang.adminapi.map.domain.vo.SearchPoiVO;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * 地图服务Feign客户端
 */
@FeignClient(contextId = "MapFeignClient", value = "xiaoyang-admin")
public interface MapFeignClient {

    /**
     * 获取区域列表
     * @return
     */
    @GetMapping("/map/city_list")
    R<List<RegionVO>> getRegionList();

    /**
     * 按照A-Z归类的城市列表信息
     * @return
     */
    @GetMapping("/map/city_pinyin_list")
    R<Map<String, List<RegionVO>>> getCityPyList();

    /**
     * 下级区划查询
     */
    @GetMapping("/map/region_children_list")
    R<List<RegionVO>> regionChildren(@RequestParam Long parentId);

    /**
     * 获取热⻔城市
     * @return
     */
    @GetMapping("/map/city_hot_list")
    R<List<RegionVO>> getHotCityList();

    /**
     * 搜索区域
     * @param placeSearchDTO
     * @return
     */
    @PostMapping("/map/search")
    R<BasePageVO<SearchPoiVO>> searchSuggestOnMap(@RequestBody PlaceSearchReqDTO placeSearchDTO);

    /**
     * 根据经纬度获取城市信息
     * @param location
     * @return
     */
    @PostMapping("/map/locate_city_by_location")
    R<RegionCityVO> locateCityByLocation(@RequestBody LocationReqDTO location);
}
