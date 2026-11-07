package com.xiaoyang.adminapi.config.feign;

import com.xiaoyang.adminapi.config.domain.dto.ArgumentDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(contextId = "argumentFeignClient", value = "xiaoyang-admin", path = "/argument")
public interface ArgumentFeignClient {

    /**
     * 根据键名获取参数
     * @param configKey
     * @return
     */
    @GetMapping("/getByConfigKey")
    ArgumentDTO getByConfigKey(@RequestParam String configKey);

    /**
     * 根据键名列表获取参数列表
     * @param configKeys
     * @return
     */
    @GetMapping("/getByConfigKeys")
    List<ArgumentDTO> getByConfigKeys(@RequestParam List<String> configKeys);
}
