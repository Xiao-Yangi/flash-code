package com.xiaoyang.commonsecurity.util;

import com.xiaoyang.commoncore.utils.ServletUtil;
import com.xiaoyang.commondomain.constants.SecurityConstants;
import com.xiaoyang.commondomain.constants.TokenConstants;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;

/**
 * 安全工具类
 */
public class SecurityUtil {

    /**
     * 获取token
     * @return
     */
    public static final String getToken() {
        return getToken(ServletUtil.getRequest());
    }

    /**
     * 从请求头中获取token
     * @param request
     * @return
     */
    public static final String getToken(HttpServletRequest request) {
        String token = request.getHeader(SecurityConstants.AUTHENTICATION);
        return replaceTokenPrefix(token);
    }

    /**
     * 裁剪token前缀
     * @param token
     * @return
     */
    public static final String replaceTokenPrefix(String token) {
        // 如果token不为空且以prefix开头则裁剪前缀
        if (StringUtils.isNotBlank(token) && token.startsWith(TokenConstants.PREFIX)) {
            token = token.replaceFirst(TokenConstants.PREFIX, "");
        }
        return token;
    }
}
