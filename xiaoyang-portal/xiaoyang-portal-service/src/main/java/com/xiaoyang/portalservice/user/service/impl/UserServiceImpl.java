package com.xiaoyang.portalservice.user.service.impl;

import cn.hutool.core.util.RandomUtil;
import com.xiaoyang.adminapi.appuser.domain.dto.AppUserDTO;
import com.xiaoyang.adminapi.appuser.domain.dto.UserEditReqDTO;
import com.xiaoyang.adminapi.appuser.domain.vo.AppUserVO;
import com.xiaoyang.adminapi.appuser.feign.AppUserFeignClient;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.constants.CommonConstants;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.exception.ServiceException;
import com.xiaoyang.commonemail.service.MailService;
import com.xiaoyang.commonemail.util.RegexUtil;
import com.xiaoyang.commonredis.service.RedisService;
import com.xiaoyang.commonsecurity.domain.dto.LoginUserDTO;
import com.xiaoyang.commonsecurity.domain.dto.TokenDTO;
import com.xiaoyang.commonsecurity.service.TokenService;
import com.xiaoyang.commonsecurity.util.JwtUtils;
import com.xiaoyang.commonsecurity.util.SecurityUtil;
import com.xiaoyang.commondomain.constants.EmailConstants;
import com.xiaoyang.portalservice.user.domain.dto.AppUserLoginDTO;
import com.xiaoyang.portalservice.user.domain.dto.EmailMessageDTO;
import com.xiaoyang.portalservice.user.domain.dto.EmaileLoginDTO;
import com.xiaoyang.portalservice.user.domain.dto.LoginDTO;
import com.xiaoyang.portalservice.user.domain.dto.WechatLoginDTO;
import com.xiaoyang.portalservice.user.service.IUserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UserServiceImpl implements IUserService {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private AppUserFeignClient appUserFeignClient;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private MailService mailService;

    @Autowired
    private RedisService redisService;

    @Value("${sms.send-limit}")
    private int sendLimit;

    /**
     * 微信登录
     * @param loginDTO
     * @return
     */
    @Override
    public TokenDTO login(LoginDTO loginDTO) {
        LoginUserDTO loginUserDTO = new LoginUserDTO();

        // 判断登录类型
        if (loginDTO instanceof WechatLoginDTO wechatLoginDTO) {
            // 微信登录
            loginByWechat(wechatLoginDTO, loginUserDTO);
        } else if (loginDTO instanceof EmaileLoginDTO emaileLoginDTO) {
            // 邮箱验证码登录
            loginByEmail(emaileLoginDTO, loginUserDTO);
        }

        log.info("登录用户: {}", loginUserDTO);
        loginUserDTO.setUserFrom(CommonConstants.USER_FROM_APP);

        return tokenService.createToken(loginUserDTO);
    }

    /**
     * 发送验证码
     * @param email
     * @return
     */
    @Override
    public String sendCode(String email) {
        // 校验邮箱
        if (!RegexUtil.checkMail(email)) {
            throw new ServiceException("邮箱格式不正确", ResultCode.ERROR_EMAIL_FORMAT.getCode());
        }

        Integer cacheObject = redisService.getCacheObject(EmailConstants.USER_EMAIL_LIMIT + email, Integer.class);
        int count = cacheObject == null ? 0 : cacheObject;
        if (count >= sendLimit) {
            throw new ServiceException("今日发送验证码次数已达到上限", ResultCode.ERROR_SEND_LIMIT.getCode());
        }

        // 生成验证码
        String verificationCode = RandomUtil.randomNumbers(EmailConstants.DEFAULT_SMS_LENGTH);
//        String subject = CommonConstants.EMAIL_TITLE + "-登录验证码";
        // 发送邮件
//        mailService.sendHtmlMail(email, subject, buildVerificationCodeHtml(CommonConstants.EMAIL_TITLE, verificationCode));

        // 生产者发送验证码（携带邮箱与验证码）
        EmailMessageDTO emailMessage = new EmailMessageDTO();
        emailMessage.setEmail(email);
        emailMessage.setCode(verificationCode);
        rabbitTemplate.convertAndSend(EmailConstants.MAIL_EXCHANGE, EmailConstants.MAIL_ROUTING_KEY, emailMessage);

        // 验证码存入redis
        redisService.setCacheObject(EmailConstants.USER_EMAIL_KEY + email, verificationCode,
                EmailConstants.USER_EMAIL_CODE_EXPIRE_TIME, TimeUnit.MINUTES);

        // 获取当前时间到第二天的0点0分0秒的秒数
        long seconds = ChronoUnit.SECONDS.between(LocalDateTime.now(),
                LocalDateTime.now().plusDays(1).withHour(0).withMinute(0).withSecond(0).withNano(0));
        redisService.setCacheObject(EmailConstants.USER_EMAIL_LIMIT + email, count + 1,
                seconds, TimeUnit.SECONDS);

        return verificationCode;
    }

    /**
     * 编辑用户
     * @param userEditReqDTO
     */
    @Override
    public void edit(UserEditReqDTO userEditReqDTO) {
        R<Void> result = appUserFeignClient.edit(userEditReqDTO);
        if (null == result || result.getCode() != ResultCode.SUCCESS.getCode()) {
            throw new ServiceException("编辑用户失败");
        }
    }

    /**
     * 获取当前登录用户信息
     * @return
     */
    @Override
    public AppUserLoginDTO getLoginUser() {
        LoginUserDTO loginUser = tokenService.getLoginUser();
        log.info("当前登录用户: {}", loginUser.getUserId());
        if (null == loginUser) {
            throw new ServiceException("用户未登录");
        }
        // 远程调用--根据id查询用户
        R<AppUserVO> result = appUserFeignClient.findById(loginUser.getUserId());
        log.info("根据id查询用户: {}", result.getData());
        if (result == null || result.getCode() != ResultCode.SUCCESS.getCode() || result.getData() == null) {
            throw new ServiceException("用户不存在");
        }

        // 对象转换
        AppUserLoginDTO appUserLoginDTO = new AppUserLoginDTO();
        BeanCopyUtil.copyProperties(loginUser, appUserLoginDTO);
        BeanCopyUtil.copyProperties(result.getData(), appUserLoginDTO);
        return appUserLoginDTO;
    }

    /**
     * 用户退出登录
     * @return
     */
    @Override
    public void logout() {
        // 在请求头中获取token
        String token = SecurityUtil.getToken();
        if (StringUtils.isEmpty(token)) {
            throw new ServiceException("用户未登录");
        }
        // 在缓存中删除用户信息
        String userId = JwtUtils.getUserId(token);
        String userName = JwtUtils.getUserName(token);
        log.info("{}退出了，用户id:{}", userName, userId);
        tokenService.delLoginUser(token);
    }

    /**
     * 根据用户id列表查询用户信息
     * @param userIdList
     * @return
     */
    @Override
    public Map<Long, AppUserDTO> listAppUsers(List<Long> userIdList) {
        R<List<AppUserVO>> result = appUserFeignClient.list(userIdList);
        if (result == null || result.getCode() != ResultCode.SUCCESS.getCode() || result.getData() == null) {
            throw new ServiceException("查询用户失败");
        }
        List<AppUserVO> appUserVoList = result.getData();
        return appUserVoList.stream().collect(Collectors.toMap(AppUserVO::getUserId, appUserVO -> {
            AppUserDTO appUserDTO = new AppUserDTO();
            BeanCopyUtil.copyProperties(appUserVO, appUserDTO);
            return appUserDTO;
        }));
    }

    /**
     * 微信登录
     * @param wechatLoginDTO
     * @param loginUserDTO
     */
    private void loginByWechat(WechatLoginDTO wechatLoginDTO, LoginUserDTO loginUserDTO) {
        log.info("微信登录, openId: {}", wechatLoginDTO.getOpenId());
        // 根据openId查询用户信息
        AppUserVO appUserVO = null;
        R<AppUserVO> result = appUserFeignClient.findByOpenId(wechatLoginDTO.getOpenId());
        if (null == result || result.getCode() != ResultCode.SUCCESS.getCode() || result.getData() == null) {
            log.info("用户不存在，开始注册用户");
            appUserVO = register(wechatLoginDTO);
        } else {
            appUserVO = result.getData();
        }
        log.info("用户存在，开始登录");
        loginUserDTO.setUserId(appUserVO.getUserId());
        loginUserDTO.setUserName(appUserVO.getNickName());
    }

    /**
     * 邮箱验证码登录
     * @param emaileLoginDTO
     * @param loginUserDTO
     */
    private void loginByEmail(EmaileLoginDTO emaileLoginDTO, LoginUserDTO loginUserDTO) {
        log.info("邮箱验证码登录, email: {}", emaileLoginDTO.getEmail());
        // 根据邮箱查询用户信息
        AppUserVO appUserVO = null;

        R<AppUserVO> result = appUserFeignClient.findByEmail(emaileLoginDTO.getEmail());
        if (result == null || result.getCode() != ResultCode.SUCCESS.getCode() || result.getData() == null) {
            log.info("用户不存在，开始注册用户");
            appUserVO = register(emaileLoginDTO);
        } else {
            appUserVO = result.getData();
        }

        log.info("用户存在，开始登录");
        // 校验验证码
        String cacheCode = redisService.getCacheObject(EmailConstants.USER_EMAIL_KEY + emaileLoginDTO.getEmail(), String.class);
        if (cacheCode == null) {
            throw new ServiceException("验证码已过期", ResultCode.ERROR_CODE_EXPIRE.getCode());
        }
        if (!cacheCode.equals(emaileLoginDTO.getCode())) {
            throw new ServiceException("验证码错误", ResultCode.ERROR_CODE.getCode());
        }
        // 验证码正确，删除验证码
        redisService.deleteObject(EmailConstants.USER_EMAIL_KEY + emaileLoginDTO.getEmail());

        // 设置登录用户信息
        loginUserDTO.setUserId(appUserVO.getUserId());
        loginUserDTO.setUserName(appUserVO.getNickName());
    }

    /**
     * 注册用户
     * @param loginDTO
     * @return
     */
    private AppUserVO register(LoginDTO loginDTO) {
        R<AppUserVO> result = null;
        if (loginDTO instanceof WechatLoginDTO wechatLoginDTO) {
            // 微信注册逻辑
            result = appUserFeignClient.registerByOpenId(wechatLoginDTO.getOpenId());
            if (result == null || result.getCode() != ResultCode.SUCCESS.getCode() || result.getData() == null) {
                log.info("微信注册失败");
                return null;
            }
        } else if (loginDTO instanceof EmaileLoginDTO emaileLoginDTO) {
            // 邮箱注册逻辑
            result = appUserFeignClient.registerByEmail(emaileLoginDTO.getEmail());
            if (result == null || result.getCode() != ResultCode.SUCCESS.getCode() || result.getData() == null) {
                log.info("邮箱注册失败");
                return null;
            }
        }
        return null == result ? null : result.getData();
    }
}
