package com.xiaoyang.adminservice.user.domain.vo;

import com.xiaoyang.commondomain.domain.vo.LoginUserVO;
import lombok.Data;

@Data
public class SysUserLoginVO extends LoginUserVO {

    /**
     * 昵称
     */
    private String nickName;

    /**
     * 身份
     */
    private String identity;

    /**
     * 状态
     */
    private String status;
}
