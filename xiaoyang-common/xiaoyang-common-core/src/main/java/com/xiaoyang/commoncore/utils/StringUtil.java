package com.xiaoyang.commoncore.utils;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.AntPathMatcher;

import java.util.List;

/**
 * 字符串工具类
 */
public class StringUtil extends StringUtils {

    /**
     * 字符串匹配
     *
     * 匹配规则：
     * 1.精确匹配
     * 2.匹配规则中包含 ? 表⽰任意单个字符;
     * 3.匹配规则中包含 * 表⽰⼀层路径内的任意字符串，不可跨层级;
     * 4.匹配规则中包含 ** 表⽰任意层路径的任意字符，可跨层级
     * @param pattern 匹配规则
     * @param str 待匹配的字符串
     * @return
     */
    public static boolean isMatch(String pattern, String str) {
        // 参数校验 pattern 和 str 是否为空
        if (StringUtils.isEmpty(pattern) || StringUtils.isEmpty(str)) {
            return false;
        }
        AntPathMatcher matcher = new AntPathMatcher();
        return matcher.match(pattern, str);
    }

    /**
     * 判断指定字符串是否与指定匹配规则链表中的任意⼀个匹配规则匹配
     * @param str
     * @param patternList
     * @return
     */
    public static boolean matches(String str, List<String> patternList) {
        if (str.isEmpty() || CollectionUtils.isEmpty(patternList)) {
            return false;
        }
        for (String pattern : patternList) {
            if (isMatch(pattern, str)) {
                return true;
            }
        }
        return false;
    }
}
