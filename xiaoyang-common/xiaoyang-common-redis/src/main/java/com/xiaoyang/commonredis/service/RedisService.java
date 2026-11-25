package com.xiaoyang.commonredis.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.xiaoyang.commoncore.utils.JsonUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Component
public class RedisService {

    @Autowired
    private RedisTemplate redisTemplate;

    /**---------- 基本操作 ----------**/

    /**
     * redis设置数据有效时间(单位秒)
     * @param key key
     * @param timeout 过期时间
     */
    public void expire(final String key, final long timeout) {
        redisTemplate.expire(key, timeout, TimeUnit.SECONDS);
    }

    /**
     * redis设置数据有效时间(指定单位)
     * @param key key
     * @param timeout 过期时间
     * @param timeUnit 时间单位
     */
    public void expire(final String key, final long timeout, final TimeUnit timeUnit) {
        redisTemplate.expire(key, timeout, timeUnit);
    }

    /**
     * 获取有效时间
     * @param key
     * @return
     */
    public Long getExpire(final String key) {
        return redisTemplate.getExpire(key);
    }

    /**
     * 判断key是否存在
     * @param key
     * @return
     */
    public Boolean hasKey(final String key) {
        return redisTemplate.hasKey(key);
    }

    /**
     * 重命名key
     * @param key 旧key
     * @param newKey 新key
     */
    public void renameKey(final String key, final String newKey) {
        redisTemplate.rename(key, newKey);
    }

    /**
     * 根据提供的键模式查找 Redis 中匹配的键
     * @param pattern
     * @return
     */
    public Collection<String> keys(final String pattern) {
        return redisTemplate.keys(pattern);
    }

    /**
     * 删除单个元素
     * @param key
     * @return
     */
    public Boolean deleteObject(final String key) {
        return redisTemplate.delete(key);
    }

    /**
     * 删除多个元素
     * @param collection
     * @return
     */
    public Boolean deleteObject(final Collection collection) {
        return redisTemplate.delete(collection) > 0;
    }

    /**---------- string操作 ----------**/

    /**
     * 缓存string数据(将数据转为Json字符串存储)
     * @param key key
     * @param value value
     * @param <T>
     */
    public <T> void setCacheObject(final String key, final T value) {
        redisTemplate.opsForValue().set(key, value);
    }

    /**
     * 缓存string数据,并设置过期时间(将数据转为Json字符串存储)
     * @param key key
     * @param value value
     * @param timeout 过期时间
     * @param unit 时间单位
     * @param <T>
     */
    public <T> void setCacheObject(final String key, final T value, final long timeout, final TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    /**
     * 缓存string数据,如果不存在则存储,存在则不存储(将数据转为Json字符串存储)
     * @param key key
     * @param value value
     * @return
     * @param <T>
     */
    public <T> Boolean setCacheObjectIfAbsent(final String key, final T value) {
        return redisTemplate.opsForValue().setIfAbsent(key, value);
    }

    /**
     * 缓存string数据,如果不存在则存储,存在则不存储,并设置过期时间(将数据转为Json字符串存储)
     * @param key key
     * @param value value
     * @param timeout 过期时间
     * @param unit  时间单位
     * @return
     * @param <T>
     */
    public <T> Boolean setCacheObjectIfAbsent(final String key, final T value, long timeout, TimeUnit unit) {
        return redisTemplate.opsForValue().setIfAbsent(key, value, timeout, unit);
    }

    /**
     * 获得缓存的数据（将缓存的数据反序列化为指定类型返回）
     * @param key key
     * @param clazz 对应数据的类
     * @return
     * @param <T>
     */
    public <T> T getCacheObject(final String key, Class<T> clazz) {
        Object o = redisTemplate.opsForValue().get(key);
        if (o == null) {
            return null;
        }
        // 将缓存的数据反序列化为指定类型返回
        return JsonUtil.string2Obj(JsonUtil.obj2String(o), clazz);
    }

    /**
     * 获得缓存的数据 （将缓存的数据反序列化为指定类型返回，支持复杂的泛型）
     * @param key
     * @param typeReference
     * @return
     * @param <T>
     */
    public <T> T getCacheObject(final String key, TypeReference<T> typeReference) {
        Object o = redisTemplate.opsForValue().get(key);
        if (o == null) {
            return null;
        }
        // 将缓存的数据反序列化为指定类型返回
        return JsonUtil.string2Obj(JsonUtil.obj2String(o), typeReference);
    }


    /**---------- list操作 ----------**/

    /**
     * 缓存list数据(插入整个list数据, 并保持原顺序)
     * @param key key
     * @param dataList 缓存的list对象
     * @return
     * @param <T>
     */
    public <T> Long setCacheList(final String key, final List<T> dataList) {
        Long count = redisTemplate.opsForList().rightPushAll(key, dataList); // 将数据插入到队列的右边
//        if (count == null) {
//            return 0L;
//        }
//        return count;
        return count == null ? 0L : count;
    }

    /**
     * 从List结构左侧插入数据（头插、入队）
     * @param key key
     * @param value 缓存的对象
     * @param <T>
     */
    public <T> void leftPushForList(final String key, final T value) {
        redisTemplate.opsForList().leftPush(key, value);
    }

    /**
     * 从List结构右侧插入数据（尾插、插入单个数据）
     * @param key key
     * @param value 缓存的对象
     * @param <T>
     */
    public <T> void rightPushForList(final String key, final T value) {
        redisTemplate.opsForList().rightPush(key, value);
    }

    /**
     * 删除左侧第一个数据 （头删）
     * @param key key
     * @param <T>
     */
    public <T> void leftPopForList(final String key) {
        redisTemplate.opsForList().leftPop(key);
    }

    /**
     * 删除右侧第一个数据 （尾删）
     * @param key
     * @param <T>
     */
    public <T> void rightPopForList(final String key) {
        redisTemplate.opsForList().rightPop(key);
    }

    /**
     * 移除List第一个匹配的元素
     * @param key
     * @param value
     * @param <T>
     */
    public <T> void removeForList(final String key, final T value) {
        // count 指定删除的数量
        // 1: 删除第一个匹配的元素
        // -1: 删除最后一个匹配的元素
        // 0: 删除所有匹配的元素
        redisTemplate.opsForList().remove(key, 1L, value);
    }

    /**
     * 移除List所有匹配的元素
     * @param key
     * @param value
     * @param <T>
     */
    public <T> void removeAllForList(final String key, final T value) {
        redisTemplate.opsForList().remove(key,0, value);
    }

    /**
     * 移除指定列表中的所有元素
     * @param key
     */
    public void removeForAllList(final String key) {
        redisTemplate.opsForList().trim(key, -1, 0);
    }

    /**
     * 设置List指定下标位置的元素
     * @param key key
     * @param index 下标
     * @param newValue 新的值
     * @param <T>
     */
    public <T> void setElementAtIndex(final String key, int index, T newValue) {
        redisTemplate.opsForList().set(key, index, newValue);
    }

    /**
     * 获得缓存的list对象
     * @param key
     * @param clazz
     * @return
     * @param <T>
     */
    public <T> List<T> getCacheList(final String key, Class<T> clazz) {
        List list = redisTemplate.opsForList().range(key, 0, -1);
        return JsonUtil.string2List(JsonUtil.obj2String(list), clazz);
        //key  : redis的key
        //0 代表第一个元素  1 ：第二个元素  2 第三个元素 依次类推    -1 最后一个元素  -2 倒数第二个元素  依次类推
        //start ： 起始索引（下标）
        //end : 结束索引（下标）
    }

    /**
     * 获得缓存的list对象 （支持复杂的泛型嵌套）
     * @param key key
     * @param typeReference 对应数据的类型
     * @return
     * @param <T>
     */
    public <T> List<T> getCacheList(final String key, TypeReference<List<T>> typeReference) {
        List list = redisTemplate.opsForList().range(key, 0, -1);
        List<T> res = JsonUtil.string2Obj(JsonUtil.obj2String(list), typeReference);
        return res;
    }

    /**
     * 根据范围获取List
     * @param key key
     * @param start 起始下标
     * @param end 结束下标
     * @param clazz 对应数据的类型
     * @return
     * @param <T>
     */
    public <T> List<T> getCacheListByRange(final String key, long start, long end, Class<T> clazz) {
        List range = redisTemplate.opsForList().range(key, start, end);
        return JsonUtil.string2List(JsonUtil.obj2String(range), clazz);
    }

    /**
     * 根据范围获取List（支持复杂的泛型嵌套 ）
     * @param key key
     * @param start 起始下标
     * @param end 结束下标
     * @param typeReference 对应数据的类型
     * @return
     * @param <T>
     */
    public <T> List<T> getCacheListByRange(final String key, long start, long end, TypeReference<List<T>> typeReference) {
        List range = redisTemplate.opsForList().range(key, start, end);
        return JsonUtil.string2Obj(JsonUtil.obj2String(range), typeReference);
    }

    /**
     * 获取指定列表长度
     * @param key
     * @return
     */
    public long getCacheListSize(final String key) {
        Long size = redisTemplate.opsForList().size(key);
        return size == null ? 0L : size;
    }

    /**
     * 保留列表前 N 项（多余项裁剪）
     * @param key
     * @param maxLen
     */
    public void trimList(final String key, final int maxLen) {
        long end = Math.max(0, maxLen - 1);
        redisTemplate.opsForList().trim(key, 0, end);
    }

    /**---------- set操作 ----------**/

    /**
     * 添加元素(单个或者多个元素)
     * @param key
     * @param member
     */
    public void addMember(final String key, Object... member) {
        redisTemplate.opsForSet().add(key, member);
    }

    /**
     * 删除元素(单个或者多个元素)
     * @param key
     * @param member
     */
    public void deleteMember(final String key, Object... member) {
        redisTemplate.opsForSet().remove(key, member);
    }

    /**
     * 获取set数据(支持复杂泛型嵌套)
     * @param key
     * @param typeReference
     * @return
     * @param <T>
     */
    public <T> Set<T> getCacheSet(final String key, TypeReference<Set<T>> typeReference) {
        Set data = redisTemplate.opsForSet().members(key);
        return JsonUtil.string2Obj(JsonUtil.obj2String(data), typeReference);
    }

    /**---------- zset操作 ----------**/

    /**
     * 添加元素
     * @param key key
     * @param value 值
     * @param seqNo 分数
     */
    public void addMemberZSet(final String key, Object value, double seqNo) {
        redisTemplate.opsForZSet().add(key, value, seqNo);
    }

    /**
     * 删除元素
     * @param key key
     * @param value 值
     */
    public void delMemberZSet(final String key, Object value) {
        redisTemplate.opsForZSet().remove(key, value);
    }

    /**
     * 根据排序分值删除
     * @param key
     * @param minScore
     * @param maxScore
     */
    public void removeZSetByScore(final String key, double minScore, double maxScore) {
        redisTemplate.opsForZSet().removeRangeByScore(key, minScore, maxScore);
    }

    /**
     * 获取有序集合数据（支持复杂的泛型嵌套）
     * @param key
     * @param typeReference
     * @return
     * @param <T>
     */
    public <T> Set<T> getCacheZSet(final String key, TypeReference<LinkedHashSet<T>> typeReference) {
        Set data = redisTemplate.opsForZSet().range(key, 0, -1);
        return JsonUtil.string2Obj(JsonUtil.obj2String(data), typeReference);
    }

    /**
     * 降序获取有序集合（支持复杂的泛型嵌套）
     * @param key
     * @param typeReference
     * @return
     * @param <T>
     */
    public <T> Set<T> getCacheZSetDesc(final String key, TypeReference<LinkedHashSet<T>> typeReference) {
        Set data = redisTemplate.opsForZSet().reverseRange(key, 0, -1);
        return JsonUtil.string2Obj(JsonUtil.obj2String(data), typeReference);
    }

    /**---------- hash操作 ----------**/

    /**
     * 缓存Map数据
     * @param key key
     * @param dataMap map
     * @param <T>
     */
    public <T> void setCacheMap(final String key, final Map<String, T> dataMap) {
        if (dataMap != null) {
            redisTemplate.opsForHash().putAll(key, dataMap);
        }
    }

    /**
     * 储存单个数据
     * @param key key
     * @param hKey 数据key
     * @param value 数据值
     * @param <T>
     */
    public <T> void setCacheMapValue(final String key, final String hKey, final T value) {
        redisTemplate.opsForHash().put(key, hKey, value);
    }

    /**
     * 删除Hash中的某条数据
     * @param key key
     * @param hKey 数据key
     * @return
     */
    public boolean deleteCacheMapValue(final String key, final String hKey) {
        return redisTemplate.opsForHash().delete(key, hKey) > 0;
    }

    /**
     * 获取缓存的map数据（支持复杂的泛型嵌套）
     * @param key key
     * @param typeReference 类型
     * @return
     * @param <T>
     */
    public <T> Map<String, T> getCacheMap(final String key, TypeReference<Map<String, T>> typeReference) {
        Map data= redisTemplate.opsForHash().entries(key);
        return JsonUtil.string2Obj(JsonUtil.obj2String(data), typeReference);
    }

    /**
     * 获取Hash中的单个数据
     * @param key key
     * @param hKey 数据key
     * @return
     * @param <T>
     */
    public <T> T getCacheMapValue(final String key, final String hKey) {
        HashOperations<String, String, T> opsForHash = redisTemplate.opsForHash();
        return opsForHash.get(key, hKey);
    }

    /**
     * 获取Hash中的多个数据
     * @param key key
     * @param hKeys 数据key集合
     * @param typeReference 类型
     * @return
     * @param <T>
     */
    public <T> List<T> getMultiCacheMapValue(final String key, final Collection<String> hKeys, TypeReference<List<T>> typeReference) {
        List data = redisTemplate.opsForHash().multiGet(key, hKeys);
        return JsonUtil.string2Obj(JsonUtil.obj2String(data), typeReference);
    }

    /**
     * 删除指定值对应的 Redis 中的键值（compare and delete）
     * @param key key
     * @param value value
     * @return
     */
    public boolean cad(String key, String value) {
        if (key.contains(StringUtils.SPACE) || value.contains(StringUtils.SPACE)) {
            return false;
        }

        String script = "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";

        // 通过lua脚本原子验证令牌和删除令牌
        Long result = (Long) redisTemplate.execute(new DefaultRedisScript<>(script, Long.class),
                Collections.singletonList(key),
                value);
        return !Objects.equals(result, 0L);
    }
}
