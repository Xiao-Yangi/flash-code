package com.xiaoyang.adminservice.map.service.impl;

import com.xiaoyang.adminapi.map.constants.MapConstants;
import com.xiaoyang.adminservice.map.domain.dto.GeoResultDTO;
import com.xiaoyang.adminservice.map.domain.dto.LocationDTO;
import com.xiaoyang.adminservice.map.domain.dto.PoiListDTO;
import com.xiaoyang.adminservice.map.domain.dto.SuggestSearchDTO;
import com.xiaoyang.adminservice.map.service.IQQMapProvider;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * 腾讯地图服务实现类
 */
@Slf4j
@Component
@RefreshScope
@ConditionalOnProperty(value = "map.type", havingValue = "qqmap")
public class QQMapServiceImpl implements IQQMapProvider {

    // 腾讯地图key
    @Value("${qqmap.key}")
    private String key;

    // 腾讯地图api服务地址
    @Value("${qqmap.apiServer}")
    private String apiServer;

    @Autowired
    private RestTemplate restTemplate;

    /**
     * 根据关键字搜索地点
     * 步骤:
     * 1. 获取url
     * 2. 发送请求获取数据
     * 3. 对象转换
     * @param suggestSearchDTO
     * @return
     */
    @Override
    public PoiListDTO searchPoiList(SuggestSearchDTO suggestSearchDTO) {
        // 构建url
        String url = String.format(
                apiServer + MapConstants.QQMAP_API_PLACE_SUGGESTION +
                        "?key=" + key +
                        "&region=" + suggestSearchDTO.getId() +
                        "&region_fix=" + 1 +
                        "&page_index=" + suggestSearchDTO.getPageIndex() +
                        "&page_size=" + suggestSearchDTO.getPageSize() +
                        "&keyword=" + suggestSearchDTO.getKeyword());
        log.info("url: {}", url);
        // 发送请求获取数据
        ResponseEntity<PoiListDTO> response = restTemplate.getForEntity(url, PoiListDTO.class);
        if (!response.getStatusCode().is2xxSuccessful()) {
            log.error("获取关键词查询结果异常", response);
            throw new ServiceException(ResultCode.QQMAP_QUERY_FAILED);
        }
        return response.getBody();
    }

    /**
     * 根据经纬度获取区划信息
     * @param locationDTO
     * @return
     */
    @Override
    public GeoResultDTO getQQMapDistrictByLonLat(LocationDTO locationDTO) {
        // 构建url
        String url = String.format(apiServer + MapConstants.QQMAP_GEOCODER +
                        "?key=" + key +
                        "&location=" + locationDTO.formatInfo());
        log.info("url: {}", url);

        // 发送请求获取数据
        ResponseEntity<GeoResultDTO> response = restTemplate.getForEntity(url, GeoResultDTO.class);
        if (!response.getStatusCode().is2xxSuccessful()) {
            log.error("根据经纬度获取区划信息结果异常", response);
            throw new ServiceException(ResultCode.QQMAP_QUERY_FAILED);
        }
        return response.getBody();
    }
}
