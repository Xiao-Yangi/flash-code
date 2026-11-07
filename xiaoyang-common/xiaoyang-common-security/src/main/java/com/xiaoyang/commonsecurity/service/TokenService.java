package com.xiaoyang.commonsecurity.service;

import com.xiaoyang.commoncore.utils.ServletUtil;
import com.xiaoyang.commondomain.constants.CacheConstants;
import com.xiaoyang.commondomain.constants.SecurityConstants;
import com.xiaoyang.commondomain.constants.TokenConstants;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.exception.ServiceException;
import com.xiaoyang.commonredis.service.RedisService;
import com.xiaoyang.commonsecurity.domain.dto.LoginUserDTO;
import com.xiaoyang.commonsecurity.domain.dto.TokenDTO;
import com.xiaoyang.commonsecurity.util.JwtUtils;
import com.xiaoyang.commonsecurity.util.SecurityUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Token服务类
 */
@Component
public class TokenService {

    /**
     * 毫秒
     */
    private final static long MILLIS_SECOND = 1000;

    /**
     * 分钟
     */
    private final static long MILLIS_MINUTE = 60 * MILLIS_SECOND;

    /**
     * 过期时间
     */
    private final static Long EXPIRE_TIME = CacheConstants.EXPIRATION;

    /**
     * token的KEY前缀
     */
    private final static String ACCESS_TOKEN = TokenConstants.LOGIN_TOKEN_KEY;

    /**
     * 120分钟
     */
    private final static Long MILLIS_MINUTE_TEN = CacheConstants.REFRESH_TIME * MILLIS_MINUTE;

    @Autowired
    private RedisService redisService;

    /**
     * 创建Token
     * @param loginUserDTO
     * @return
     */
    public TokenDTO createToken(LoginUserDTO loginUserDTO) {
        String token = UUID.randomUUID().toString();
        loginUserDTO.setToken(token);
        refreshToken(loginUserDTO);

        Map<String, Object> claims = new HashMap<>();
        claims.put(SecurityConstants.USER_KEY, token);
        claims.put(SecurityConstants.USER_ID, loginUserDTO.getUserId());
        claims.put(SecurityConstants.USER_FROM, loginUserDTO.getUserFrom());
        claims.put(SecurityConstants.USERNAME, loginUserDTO.getUserName());

        TokenDTO tokenDTO = new TokenDTO();
        tokenDTO.setAccessToken(JwtUtils.createToken(claims));
        tokenDTO.setExpires(EXPIRE_TIME);

        return tokenDTO;
    }

    /**
     * 根据token获取登录用户
     * @param token
     * @return
     */
    public LoginUserDTO getLoginUser(String token) {
        LoginUserDTO user = null;

        try {
            if (StringUtils.isNotBlank(token)) {
                String userKey = JwtUtils.getUserKey(token);
                user = redisService.getCacheObject(getTokenKey(userKey), LoginUserDTO.class);
                if (null == user) {
                    throw new ServiceException(ResultCode.TOKEN_INVALID);
                }
                return user;
            }
        } catch (Exception e){
            throw new ServiceException(ResultCode.TOKEN_CHECK_FAILED);
        }

        return user;
    }

    /**
     * 根据request获取登录用户
     * @param request
     * @return
     */
    public LoginUserDTO getLoginUser(HttpServletRequest request) {
        String token = SecurityUtil.getToken(request);
        return getLoginUser(token);
    }

    /**
     * 根据request获取登录用户
     * @return
     */
    public LoginUserDTO getLoginUser() {
        return getLoginUser(ServletUtil.getRequest());
    }

    /**
     * 设置登录用户
     * @param loginUserDTO
     */
    public void setLoginUser(LoginUserDTO loginUserDTO) {
        // 设置登录用户
        if (null != loginUserDTO && StringUtils.isNotEmpty(loginUserDTO.getToken())) {
            refreshToken(loginUserDTO);
        }
    }

    /**
     * 删除登录用户
     * @param token
     */
    public void delLoginUser(String token) {
        if (StringUtils.isNotEmpty(token)) {
            String userKey = JwtUtils.getUserKey(token);
            redisService.deleteObject(getTokenKey(userKey));
        }
    }

    /**
     * 删除用户Token
     * @param userId
     * @param userFrom
     */
    public void delUser(Long userId, String userFrom) {
        if (null == userId) {
            return;
        }
        Collection<String> tokens = redisService.keys(ACCESS_TOKEN + "*");
        for (String token : tokens) {
            LoginUserDTO user = redisService.getCacheObject(token, LoginUserDTO.class);
            if (null != user && userId.equals(user.getUserId()) && userFrom.equals(user.getUserFrom())) {
                redisService.deleteObject(token);
            }
        }
    }

    /**
     * 验证Token是否小于120分钟 是则刷新
     * @param loginUserDTO
     */
    public void verifyToken(LoginUserDTO loginUserDTO) {
        long expireTime = loginUserDTO.getExpireTime(); // 剩余过期时间
        long currentTime = System.currentTimeMillis();  // 当前时间
        if (expireTime - currentTime <= MILLIS_MINUTE_TEN) {
            refreshToken(loginUserDTO);
        }
    }

    /**
     * 缓存用户信息设置令牌有效期
     * @param loginUserDTO
     */
    public void refreshToken(LoginUserDTO loginUserDTO) {
        loginUserDTO.setLoginTime(System.currentTimeMillis());
        loginUserDTO.setExpireTime(System.currentTimeMillis() + EXPIRE_TIME * MILLIS_MINUTE);
        String userKey = getTokenKey(loginUserDTO.getToken());
        redisService.setCacheObject(userKey, loginUserDTO, MILLIS_MINUTE, TimeUnit.MINUTES);
    }

    /**
     * 拼接Token前缀
     * @param token
     * @return
     */
    private String getTokenKey(String token) {
        return ACCESS_TOKEN + token;
    }
}
