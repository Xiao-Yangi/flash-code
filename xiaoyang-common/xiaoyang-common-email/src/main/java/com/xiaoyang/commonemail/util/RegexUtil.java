package com.xiaoyang.commonemail.util;

import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

/**
 * 正则表达式工具类
 */
public class RegexUtil {

    private static final String emailRegex = "^[a-z0-9]+([._\\\\-]*[a-z0-9])*@([a-z0-9]+[-a-z0-9]*[a-z0-9]+.){1,63}[a-z0-9]+$";

    /**
     * 邮箱：xxx@xx.xxx(形如：abc@qq.com)
     * @param content
     * @return
     */
    public static boolean checkMail(String content) {
        if (!StringUtils.hasText(content)) {
            return false;
        }
        return Pattern.matches(emailRegex, content);
    }
}
