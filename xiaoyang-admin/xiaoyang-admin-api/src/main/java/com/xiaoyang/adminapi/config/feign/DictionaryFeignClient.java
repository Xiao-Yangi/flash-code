package com.xiaoyang.adminapi.config.feign;

import com.xiaoyang.adminapi.config.domain.dto.DictionaryDataDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@FeignClient(contextId = "dictionaryFeignClient", value = "xiaoyang-admin")
public interface DictionaryFeignClient {

    /**
     * 根据类型获取字典数据列表
     * @param typeKey
     * @return
     */
    @GetMapping("/dictionary_data/type")
    List<DictionaryDataDTO> selectDictDataByType(@RequestParam String typeKey);

    /**
     * 根据类型列表获取字典数据列表
     * @param typeKeys
     * @return
     */
    @PostMapping("/dictionary_data/types")
    Map<String, List<DictionaryDataDTO>> selectDictDataByTypes(@RequestBody List<String> typeKeys);

    /**
     * 根据数据键获取字典数据
     * @param dataKey
     * @return
     */
    @GetMapping("/dictionary_data/key")
    DictionaryDataDTO selectDictDataByKey(@RequestParam String dataKey);

    /**
     * 根据多个数据键获取多个字典数据
     * @param dataKeys
     * @return
     */
    @PostMapping("/dictionary_data/keys")
    List<DictionaryDataDTO> selectDictDataByKeys(@RequestBody List<String> dataKeys);
}
