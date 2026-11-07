package com.xiaoyang.commoncore.utils;

import org.springframework.beans.BeanUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Bean 拷贝工具类
 */
public class BeanCopyUtil extends BeanUtils {

    /**
     * 集合数据的拷⻉
     * @param sourceList 数据源集合
     * @param target     目标集合
     * @return
     * @param <S> 源目标类型
     * @param <T> 目标对象类型
     */
    public static <S, T> List<T> copyListProperties(List<S> sourceList, Supplier<T> target) {
        List<T> list = new ArrayList<>(sourceList.size());
        for (S source : sourceList) {
            T t = target.get();
            copyProperties(source, t);
            list.add(t);
        }
        return list;
    }
}
