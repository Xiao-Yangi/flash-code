package com.xiaoyang.adminapi.map.constants;

public class MapConstants {

    // 城市级别
    public static final Integer CITY_LEVEL = 2;

    // 城市列表缓存key
    public static final String CACHE_MAP_CITY_KEY = "map:city:id";

    // 按照A-Z归类的城市列表信息缓存key
    public static final String CACHE_MAP_CITY_PY_KEY = "map:city:py";

    // 城市子级列表缓存key
    public static final String CACHE_MAP_CITY_CHILDREN_KEY = "map:city:children:";

    // 热门城市列表缓存key
    public static final String CACHE_MAP_CITY_HOT_KEY = "map:city:hot:";

    // 腾讯地图搜索地点列表接口
    public static final String QQMAP_API_PLACE_SUGGESTION = "/ws/place/v1/suggestion";

    // 腾讯地图经纬度接口
    public static final String QQMAP_GEOCODER = "/ws/geocoder/v1";

    // 热门城市列表缓存key
    public static final String CACHE_MAP_HOT_CITY = "sys_hot_city";
}
