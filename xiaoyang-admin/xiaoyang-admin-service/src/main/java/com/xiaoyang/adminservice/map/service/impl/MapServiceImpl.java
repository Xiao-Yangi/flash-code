package com.xiaoyang.adminservice.map.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.github.benmanes.caffeine.cache.Cache;
import com.xiaoyang.adminapi.map.constants.MapConstants;
import com.xiaoyang.adminapi.map.domain.dto.LocationReqDTO;
import com.xiaoyang.adminapi.map.domain.dto.PlaceSearchReqDTO;
import com.xiaoyang.adminservice.config.service.ISysArgumentService;
import com.xiaoyang.adminservice.map.domain.dto.*;
import com.xiaoyang.adminservice.map.domain.entity.SysRegion;
import com.xiaoyang.adminservice.map.mapper.RegionMapper;
import com.xiaoyang.adminservice.map.service.IMapService;
import com.xiaoyang.adminservice.map.service.IQQMapProvider;
import com.xiaoyang.commoncache.utils.CacheUtil;
import com.xiaoyang.commoncore.domain.dto.BasePageDTO;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commoncore.utils.PageUtil;
import com.xiaoyang.commonredis.service.RedisService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class MapServiceImpl implements IMapService {

    @Autowired
    private RegionMapper regionMapper;

    @Autowired
    private RedisService redisService;

    @Autowired
    private Cache<String, Object> caffeineCache;

    @Autowired
    private IQQMapProvider mapProvider;

    @Autowired
    private ISysArgumentService sysArgumentService;

    @PostConstruct
    public void init() {
        // 查询数据库
        List<SysRegion> list = regionMapper.selectAllRegion();

        // 初始化缓存
        log.info("初始化缓存");
        initCache(list);
        loadCityPinyinInfo(list);
    }

    /**
     * 初始化区域列表
     * @param list
     */
    private void initCache(List<SysRegion> list) {
        List<RegionDTO> result = new ArrayList<>();
        for (SysRegion sysRegion : list) {
            if (sysRegion.getLevel().equals(MapConstants.CITY_LEVEL)) {
                RegionDTO regionDTO = new RegionDTO();
                // 实体转 dto
                BeanCopyUtil.copyProperties(sysRegion, regionDTO);
                result.add(regionDTO);
            }
        }
        // 设置缓存
        CacheUtil.setL2Cache(redisService, MapConstants.CACHE_MAP_CITY_KEY, result, caffeineCache, 120L, TimeUnit.MINUTES);
    }

    /**
     * 加载城市拼音信息
     * @param list
     */
    private void loadCityPinyinInfo(List<SysRegion> list) {
        Map<String, List<RegionDTO>> map = new TreeMap<>();
        for (SysRegion sysRegion : list) {
            if (sysRegion.getLevel().equals(MapConstants.CITY_LEVEL)) {
                RegionDTO regionDTO = new RegionDTO();
                BeanCopyUtil.copyProperties(sysRegion, regionDTO);
                // 首字母大写
                String firsrChar = regionDTO.getPinyin().toUpperCase().substring(0, 1);
                // 首字母出现过 直接加入列表中
                if (map.containsKey(firsrChar)) {
                    map.get(firsrChar).add(regionDTO);
                } else {
                    // 首字母 没有出现过
                    List<RegionDTO> regionDTOList = new ArrayList<>();
                    regionDTOList.add(regionDTO);
                    map.put(firsrChar, regionDTOList);
                }
            }
        }
        // 设置缓存
        CacheUtil.setL2Cache(redisService, MapConstants.CACHE_MAP_CITY_PY_KEY, map, caffeineCache, 120L, TimeUnit.MINUTES);
    }

    /**
     * 获取区域列表
     * @return
     */
    @Override
    public List<RegionDTO> getReginList() {
        // 从缓存中获取数据
        List<RegionDTO> result = CacheUtil.getL2Cache(redisService, MapConstants.CACHE_MAP_CITY_KEY,
                new TypeReference<List<RegionDTO>>() {}, caffeineCache);
        return result;
    }

    /**
     * 按照A-Z归类的城市列表信息
     * @return
     */
    @Override
    public Map<String, List<RegionDTO>> getCityPyList() {
        Map<String, List<RegionDTO>> l2Cache = CacheUtil.getL2Cache(redisService, MapConstants.CACHE_MAP_CITY_PY_KEY, new TypeReference<Map<String, List<RegionDTO>>>() {
        }, caffeineCache);
        return l2Cache;
    }

    /**
     * 根据 parentId 获取下级区划
     * @param parentId
     * @return
     */
    @Override
    public List<RegionDTO> regionChildren(Long parentId) {
        // 查询缓存
        String key = MapConstants.CACHE_MAP_CITY_CHILDREN_KEY + parentId;
        List<RegionDTO> cacheResult = CacheUtil.getL2Cache(redisService, key, new TypeReference<List<RegionDTO>>() {}, caffeineCache);
        if (cacheResult != null) {
            return cacheResult;
        }
        // 缓存没有数据库 查询数据库
        List<RegionDTO> result = new ArrayList<>();

        // 查询数据库
        List<SysRegion> list = regionMapper.selectAllRegion();
        for (SysRegion sysRegion : list) {
            if (sysRegion.getParentId() != null && sysRegion.getParentId().equals(parentId)) {
                RegionDTO regionDTO = new RegionDTO();
                // 实体转 dto
                BeanCopyUtil.copyProperties(sysRegion, regionDTO);
                result.add(regionDTO);
            }
        }
        // 设置缓存
        CacheUtil.setL2Cache(redisService, key, result, caffeineCache, 120L, TimeUnit.MINUTES);
        return result;
    }

    /**
     * 获取热门城市列表
     * @return
     */
    @Override
    public List<RegionDTO> getHotCityList() {

        // 查询缓存
        List<RegionDTO> cacheResult = CacheUtil.getL2Cache(redisService, MapConstants.CACHE_MAP_CITY_HOT_KEY, new TypeReference<List<RegionDTO>>() {}, caffeineCache);
        if (cacheResult != null) {
            return cacheResult;
        }

        // 查询数据库
        log.info("从数据库中获取数据");
        // String ids = "35, 108, 236, 122, 234, 109, 113, 203, 289, 288"; // 热门城市 ids 北京、上海、深圳、杭州、广州、南京、苏州、武汉、成都、重庆
        String ids = sysArgumentService.getByConfigKey(MapConstants.CACHE_MAP_HOT_CITY).getValue();
        List<Long> idList = new ArrayList<>();
        for (String id : ids.split(", ")) {
            idList.add(Long.valueOf(id));
        }
        // 查询结果
//        List<RegionDTO> result = new ArrayList<>();
//        for (SysRegion sysRegion : regionMapper.selectBatchIds(idList)) {
//            RegionDTO regionDTO = new RegionDTO();
//            // 实体转 dto
//            BeanCopyUtil.copyProperties(sysRegion, regionDTO);
//            result.add(regionDTO);
//        }

        List<SysRegion> sysRegions = regionMapper.selectBatchIds(idList);
        List<RegionDTO> result = BeanCopyUtil.copyListProperties(sysRegions, RegionDTO::new);

        // 设置缓存
        CacheUtil.setL2Cache(redisService, MapConstants.CACHE_MAP_CITY_HOT_KEY, result, caffeineCache, 120L, TimeUnit.MINUTES);
        return result;
    }

    /**
     * 搜索区域
     * @param placeSearchDTO
     * @return
     */
    @Override
    public BasePageDTO<SearchPoiDTO> searchSuggestOnMap(PlaceSearchReqDTO placeSearchDTO) {
        // 1. 构造腾讯地图请求参数
        SuggestSearchDTO suggestSearchDTO = new SuggestSearchDTO();
        BeanCopyUtil.copyProperties(placeSearchDTO, suggestSearchDTO);
        suggestSearchDTO.setPageIndex(placeSearchDTO.getPageNo());
        suggestSearchDTO.setId(String.valueOf(placeSearchDTO.getId()));
        log.info("请求参数: {}", suggestSearchDTO);

        // 2. 调用腾讯地图接口
        PoiListDTO poiListDTO = mapProvider.searchPoiList(suggestSearchDTO);
        log.info("响应结果: {}", poiListDTO.toString());

        // 3. 对象转换
        List<PoiDTO> poiDTOList = poiListDTO.getData();
        BasePageDTO<SearchPoiDTO> result = new BasePageDTO<>();
        result.setTotals(poiListDTO.getCount());
        result.setTotalPages(PageUtil.getTotalPages(poiListDTO.getCount(), placeSearchDTO.getPageSize()));

        List<SearchPoiDTO> pageRes = new ArrayList<>();
        for (PoiDTO poiDTO : poiDTOList) {
            SearchPoiDTO searchPoiDTO = new SearchPoiDTO();
            BeanCopyUtil.copyProperties(poiDTO, searchPoiDTO);
            searchPoiDTO.setLongitude(poiDTO.getLocation().getLng());
            searchPoiDTO.setLatitude(poiDTO.getLocation().getLat());
            pageRes.add(searchPoiDTO);
        }
        result.setList(pageRes);
        return result;
    }

    /**
     * 根据位置信息定位城市
     * @param location
     * @return
     */
    @Override
    public RegionCityDTO locateCityByLocation(LocationReqDTO location) {
        // 1. 构造腾讯地图请求参数
        LocationDTO locationDTO = new LocationDTO();
        BeanCopyUtil.copyProperties(location, locationDTO);
        log.info("请求参数: {}", locationDTO);

        RegionCityDTO result = new RegionCityDTO();

        // 2. 调用腾讯地图接口
        GeoResultDTO qqMapDistrictByLonLat = mapProvider.getQQMapDistrictByLonLat(locationDTO);
        log.info("响应结果: {}", qqMapDistrictByLonLat.toString());
        if (qqMapDistrictByLonLat != null
                && qqMapDistrictByLonLat.getResult() != null
                && qqMapDistrictByLonLat.getResult().getAd_info() != null) {
            String cityName = qqMapDistrictByLonLat.getResult().getAd_info().getCity();

            // 3. 查询缓存
            List<RegionDTO> list = CacheUtil.getL2Cache(redisService, MapConstants.CACHE_MAP_CITY_KEY, new TypeReference<List<RegionDTO>>() {}, caffeineCache);
            for (RegionDTO regionDTO : list) {
                if (regionDTO.getFullName().equals(cityName)) {
                    BeanCopyUtil.copyProperties(regionDTO, result);
                    return result;
                }
            }
        }

        return result;
    }


    /**
     * 获取区域列表V3版本
     * 步骤:
     * 1. 声明空列表
     * 2. 查询本地缓存 获取区域列表 如果有直接返回, 否则查询redis缓存
     * 3. 查询redis缓存 获取区域列表 如果有直接返回, 否则查询数据库
     * 4. 查询数据库
     * 5. 提取城市数据列表, 并转换对象返回
     */
//    @Override
    public List<RegionDTO> getReginListV3() {
        List<RegionDTO> result = new ArrayList<>();

        // 查询本地缓存
        List<RegionDTO> cacheResult = CacheUtil.getL2Cache(redisService, MapConstants.CACHE_MAP_CITY_KEY, new TypeReference<List<RegionDTO>>() {
        }, caffeineCache);
        if (cacheResult != null) {
            return cacheResult;
        }

        List<SysRegion> list = regionMapper.selectAllRegion();
        for (SysRegion sysRegion : list) {
            if (sysRegion.getLevel().equals(MapConstants.CITY_LEVEL)) {
                RegionDTO regionDTO = new RegionDTO();
                // 实体转 dto
                BeanCopyUtil.copyProperties(sysRegion, regionDTO);
                result.add(regionDTO);
            }
        }
        // 将数据存入缓存
        CacheUtil.setL2Cache(redisService, MapConstants.CACHE_MAP_CITY_KEY, result, caffeineCache, 120L, TimeUnit.MINUTES);
        return result;
    }


    /**
     * 获取区域列表V2版本
     * 步骤:
     * 1. 声明空列表
     * 2. 查询redis缓存 获取区域列表 如果有直接返回, 否则查询数据库
     * 3. 查询数据库
     * 4. 提取城市数据列表, 并转换对象返回
     * @return
     */
//    @Override
    public List<RegionDTO> getReginListV2() {
        List<RegionDTO> result = new ArrayList<>();
        // 查询redis
        List<RegionDTO> cacheObject = redisService.getCacheObject(MapConstants.CACHE_MAP_CITY_KEY, new TypeReference<List<RegionDTO>>() {
        });
        if (cacheObject != null) {
            return cacheObject;
        }
        // redis中没有数据 查询数据库
        List<SysRegion> list = regionMapper.selectAllRegion();
        for (SysRegion sysRegion : list) {
            if (sysRegion.getLevel().equals(MapConstants.CITY_LEVEL)) {
                RegionDTO regionDTO = new RegionDTO();
                // 实体转 dto
                BeanCopyUtil.copyProperties(sysRegion, regionDTO);
                result.add(regionDTO);
            }
        }
        // 将数据存入redis
        redisService.setCacheObject(MapConstants.CACHE_MAP_CITY_KEY, result);
        return result;
    }

    /**
     * 获取区域列表V1版本
     * 步骤:
     * 1. 声明空列表
     * 2. 查询数据库
     * 3. 提取城市数据列表, 并转换对象返回
     * @return
     */
//    @Override
    public List<RegionDTO> getReginListV1() {
        List<RegionDTO> result = new ArrayList<>();
        List<SysRegion> list = regionMapper.selectAllRegion();
        for (SysRegion sysRegion : list) {
            if (sysRegion.getLevel().equals(MapConstants.CITY_LEVEL)) {
                RegionDTO regionDTO = new RegionDTO();
                // 实体转 dto
                BeanCopyUtil.copyProperties(sysRegion, regionDTO);
                result.add(regionDTO);
            }
        }
        return result;
    }
}
