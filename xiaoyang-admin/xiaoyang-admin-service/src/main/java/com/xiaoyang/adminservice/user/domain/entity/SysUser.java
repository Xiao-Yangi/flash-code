package com.xiaoyang.adminservice.user.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;

import com.xiaoyang.commoncore.domain.entity.BaseDO;
import lombok.Data;

/**
 * 管理端人员表
 * @author xiaoyang
 * @since 2026-08-26
 */
@Data
@TableName("sys_user")
public class SysUser extends BaseDO {

    /**
     * 昵称
     */
    private String nickName;

    /**
     * 电话
     */
    private String phoneNumber;

    /**
     * 密码
     */
    private String password;

    /**
     * 身份
     */
    private String identity;

    /**
     * 备注
     */
    private String remark;

    /**
     * 状态
     */
    private String status;
}
