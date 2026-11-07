package com.xiaoyang.gateway.filter;

import com.xiaoyang.commoncore.utils.ServletUtil;
import com.xiaoyang.commoncore.utils.StringUtil;
import com.xiaoyang.commondomain.constants.SecurityConstants;
import com.xiaoyang.commondomain.constants.TokenConstants;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commonredis.service.RedisService;
import com.xiaoyang.commonsecurity.util.JwtUtils;
import com.xiaoyang.gateway.config.IgnoreWhiteProperties;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 网关过滤器
 */
@Slf4j
@Component
public class AuthFilter implements GlobalFilter, Ordered {

    @Autowired
    private IgnoreWhiteProperties ignoreWhiteProperties;

    @Autowired
    private RedisService redisService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 1. 获取请求路径
        ServerHttpRequest request = exchange.getRequest();

        // 2. 获取请求路由
        String url = request.getURI().getPath();

        if (StringUtil.matches(url, ignoreWhiteProperties.getWhites())) {
            return chain.filter(exchange);
        }

        // 3. 获取token
        String token = getToken(request);
        if (StringUtils.isEmpty(token)) {
            return unauthorizedResponse(exchange, ResultCode.TOKEN_EMPTY);
        }

        // 4.根据令牌获取有效信息
        Claims claims;
        try {
            claims = JwtUtils.pareToken(token);
            if (claims == null) {
                return unauthorizedResponse(exchange, ResultCode.TOKEN_INVALID);
            }
        } catch (Exception e) {
            return unauthorizedResponse(exchange, ResultCode.TOKEN_INVALID);
        }

        // 5. 获取Redis中的key
        String userKey = JwtUtils.getUserKey(token);
        Boolean isLogin = redisService.hasKey(getTokenKey(userKey)); // 根据用户key查询redis
        if (!isLogin) {
            return unauthorizedResponse(exchange, ResultCode.LOGIN_STATUS_OVERTIME);
        }

        // 6. 设置用户信息
        String userId = JwtUtils.getUserId(claims);
        String userName = JwtUtils.getUserName(claims);
        String userFrom = JwtUtils.getUserFrom(claims);
        if (StringUtils.isEmpty(userId) || StringUtils.isEmpty(userName)) {
            return unauthorizedResponse(exchange, ResultCode.TOKEN_INVALID);
        }

        // 7. 设置用户信息到请求
        ServerHttpRequest.Builder mutate = request.mutate();
        addHeader(mutate, SecurityConstants.USER_KEY, userKey);
        addHeader(mutate, SecurityConstants.USER_ID, userId);
        addHeader(mutate, SecurityConstants.USERNAME, userName);
        addHeader(mutate, SecurityConstants.USER_FROM, userFrom);

        // 8. 加上header信息之后继续执行
        return chain.filter(exchange.mutate().request(mutate.build()).build());
    }

    /**
     * 获取token的key--拼接前缀
     * @param token
     * @return
     */
    private String getTokenKey(String token) {
        return TokenConstants.LOGIN_TOKEN_KEY + token;
    }

    /**
     * 添加请求头
     * @param mutate
     * @param userKey
     * @param value
     */
    private void addHeader(ServerHttpRequest.Builder mutate, String userKey, Object value) {
        if (value == null) return;
        String valueStr = value.toString();
        String valueEncode = ServletUtil.urlEncode(valueStr);
        mutate.header(userKey, valueEncode);
    }

    /**
     * 返回未授权响应
     * @param exchange
     * @param resultCode
     * @return
     */
    private Mono<Void> unauthorizedResponse(ServerWebExchange exchange, ResultCode resultCode) {
        log.error("[鉴权异常处理]请求路径:{}", exchange.getRequest().getPath());
        int retCode = Integer.parseInt(String.valueOf(resultCode.getCode()).substring(0,3));

        return ServletUtil.webFluxResponseWriter(exchange.getResponse(), HttpStatus.valueOf(retCode),
                resultCode.getMsg(), resultCode.getCode());
    }

    /**
     * 从请求头中获取token
     * @param request
     * @return
     */
    private String getToken(ServerHttpRequest request) {
        String token = request.getHeaders().getFirst(SecurityConstants.AUTHENTICATION);
        if (StringUtils.isNotEmpty(token) && token.startsWith(TokenConstants.PREFIX)) {
            token = token.replaceFirst(TokenConstants.PREFIX, "");
        }
        return token;
    }

    /**
     * 过滤器的顺序
     * @return
     */
    @Override
    public int getOrder() {
        return -200;
    }
}
