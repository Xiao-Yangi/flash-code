package com.xiaoyang.portalservice.user.controller;

import com.xiaoyang.adminapi.appuser.domain.dto.UserEditReqDTO;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.commondomain.domain.vo.TokenVO;
import com.xiaoyang.commonsecurity.domain.dto.TokenDTO;
import com.xiaoyang.portalservice.user.domain.dto.AppUserLoginDTO;
import com.xiaoyang.portalservice.user.domain.dto.EmaileLoginDTO;
import com.xiaoyang.portalservice.user.domain.vo.AppUserLoginVO;
import com.xiaoyang.portalservice.user.domain.dto.WechatLoginDTO;
import com.xiaoyang.portalservice.user.service.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * C端用户相关接口
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private IUserService userService;

    /**
     * 微信注册登录
     * @param wechatLoginDTO
     * @return
     */
    @PostMapping("/login/wechat")
    public R<TokenVO> login(@RequestBody @Validated WechatLoginDTO wechatLoginDTO) {
        TokenDTO tokenDTO = userService.login(wechatLoginDTO);
        TokenVO result = new TokenVO();
        BeanCopyUtil.copyProperties(tokenDTO, result);
        return R.ok(result);
    }

    /**
     * 发送验证码
     * @param email 邮箱
     * @return 验证码
     */
    @GetMapping("/send_code")
    public R<String> sendCode(@RequestParam String email) {
        return R.ok(userService.sendCode(email));
    }

    /**
     * 邮箱注册登录
     * @param emaileLoginDTO
     * @return
     */
    @PostMapping("/login/email")
    public R<TokenVO> login(@RequestBody @Validated EmaileLoginDTO emaileLoginDTO) {
        TokenDTO tokenDTO = userService.login(emaileLoginDTO);
        TokenVO result = new TokenVO();
        BeanCopyUtil.copyProperties(tokenDTO, result);
        return R.ok(result);
    }

    /**
     * 编辑用户
     * @param userEditReqDTO
     * @return
     */
    @PutMapping("/edit")
    public R<Void> edit(@RequestBody @Validated UserEditReqDTO userEditReqDTO) {
        userService.edit(userEditReqDTO);
        return R.ok();
    }

    /**
     * 获取当前登录用户信息
     * @return
     */
    @GetMapping("/login_info/get")
    public R<AppUserLoginVO> getLoginUser() {
        AppUserLoginDTO appUserLoginDTO = userService.getLoginUser();
        AppUserLoginVO result = new AppUserLoginVO();
        BeanCopyUtil.copyProperties(appUserLoginDTO, result);
        return R.ok(result);
    }

    /**
     * 用户退出登录
     * @return
     */
    @DeleteMapping("/logout")
    public R<Void> logout() {
        userService.logout();
        return R.ok();
    }
}
