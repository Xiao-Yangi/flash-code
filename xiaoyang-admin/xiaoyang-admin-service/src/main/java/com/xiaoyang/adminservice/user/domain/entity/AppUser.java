package com.xiaoyang.adminservice.user.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoyang.commoncore.domain.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用端人员表
 * @author xiaoyang
 * @since 2026-08-28
 */
@Data
@TableName("app_user")
@EqualsAndHashCode(callSuper = false)
public class AppUser extends BaseDO {

    /**
     * 昵称
     */
    private String nickName;

    /**
     * 电话
     */
    private String phoneNumber;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 微信openId
     */
    private String openId;

    /**
     * 头像
     */
    private String avatar;
}
