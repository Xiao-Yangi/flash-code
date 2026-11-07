package com.xiaoyang.commoncache.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.github.benmanes.caffeine.cache.Cache;
import com.xiaoyang.commonredis.service.RedisService;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

/**
 * 二级缓存工具类
 */
@Slf4j
public class CacheUtil {

    // 存储数据的方法
    /**
     * 读二级缓存
     * @param redisService
     * @param key
     * @param typeReference
     * @param caffeineCache
     * @return
     * @param <T>
     */
    public static <T> T getL2Cache(RedisService redisService, String key, TypeReference<T> typeReference, Cache<String, Object> caffeineCache) {
        // 从一级缓存(本地)中获取数据
        T res = (T) caffeineCache.getIfPresent(key);
        if (res != null) {
            log.info("从本地缓存获取数据:{}", res);
            return res;
        }

        // 从二级缓存redis中获取数据 在将数据存储到一级缓存
        res = redisService.getCacheObject(key, typeReference);
        if (res != null) {
            log.info("从redis缓存获取数据:{}", res);
            caffeineCache.put(key, res);
            return res;
        }

        // 从数据库中查询数据存储一级缓存和二级缓存--业务代码实现
        // 返回 null 时在数据库中查询数据 在调用setL2Cache()方法存储一级缓存和二级缓存
        return null;
    }

    // 查询数据的方法
    /**
     * 存储一级缓存(本地存储)
     * @param key
     * @param value
     * @param caffeineCache
     * @param <T>
     */
    public static <T> void setL2Cache(String key, T value, Cache<String, Object> caffeineCache) {
        caffeineCache.put(key, value);
    }

    /**
     * 存储一级缓存(本地存储)和二级缓存(redis)
     * @param redisService
     * @param key
     * @param value
     * @param caffeineCache
     * @param <T>
     */
    public static <T> void setL2Cache(RedisService redisService, String key, T value,
                                      Cache<String, Object> caffeineCache,
                                      long timeout, TimeUnit unit) {
        redisService.setCacheObject(key, value, timeout, unit);
        caffeineCache.put(key, value);
    }
}
