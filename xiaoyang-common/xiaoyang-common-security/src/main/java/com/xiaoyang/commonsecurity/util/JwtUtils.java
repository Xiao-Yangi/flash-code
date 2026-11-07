package com.xiaoyang.commonsecurity.util;

import com.xiaoyang.commondomain.constants.SecurityConstants;
import com.xiaoyang.commondomain.constants.TokenConstants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import java.util.Map;

/**
 * JWT工具类
 */
public class JwtUtils {

    /**
     * 令牌密钥
     */
    private static final String secret = TokenConstants.SECRET;

    /**
     * 从原始数据生成令牌
     * @param claims
     * @return
     */
    public static String createToken(Map<String, Object> claims) {
        return Jwts.builder().setClaims(claims).signWith(SignatureAlgorithm.HS512, secret).compact();
    }

    /**
     * 根据令牌获取数据
     * @param token
     * @return
     */
    public static Claims pareToken(String token) {
        return Jwts.parser().setSigningKey(secret).parseClaimsJws(token).getBody();
    }

    /**
     * 从令牌中获取用户标识
     * @param token
     * @return
     */
    public static String getUserKey(String token) {
        Claims claims = pareToken(token);
        return getValue(claims, SecurityConstants.USER_KEY);
    }

    /**
     * 从令牌中获取用户标识
     * @param claims
     * @return
     */
    public static String getUserKey(Claims claims) {
        return getValue(claims, SecurityConstants.USER_KEY);
    }

    /**
     * 从令牌中获取用户ID
     * @param claims
     * @return
     */
    public static String getUserId(Claims claims) {
        return getValue(claims, SecurityConstants.USER_ID);
    }

    /**
     * 从令牌中获取用户ID
     * @param token
     * @return
     */
    public static String getUserId(String token) {
        Claims claims = pareToken(token);
        return getValue(claims, SecurityConstants.USER_ID);
    }

    /**
     * 从令牌中获取用户来源
     * @param claims
     * @return
     */
    public static String getUserFrom(Claims claims) {
        return getValue(claims, SecurityConstants.USER_FROM);
    }

    /**
     * 从令牌中获取用户来源
     * @param token
     * @return
     */
    public static String getUserFrom(String token) {
        Claims claims = pareToken(token);
        return getValue(claims, SecurityConstants.USER_FROM);
    }

    /**
     * 从令牌中获取用户名
     * @param claims
     * @return
     */
    public static String getUserName(Claims claims) {
        return getValue(claims, SecurityConstants.USERNAME);
    }

    /**
     * 从令牌中获取用户名
     * @param token
     * @return
     */
    public static String getUserName(String token) {
        Claims claims = pareToken(token);
        return getValue(claims, SecurityConstants.USERNAME);
    }


    /**
     * 从令牌中获取值
     * @param claims
     * @param key
     * @return
     */
    public static String getValue(Claims claims, String key) {
        Object value = claims.get(key);
        if (value == null) {
            return "";
        }

        return value.toString();
    }
}
