package com.xiaoyang.portalservice.user.domain.vo;

import com.xiaoyang.commondomain.domain.vo.LoginUserVO;
import lombok.Data;

@Data
public class AppUserLoginVO extends LoginUserVO {

    /**
     * 用户头像
     */
    private String avatar;

    /**
     * 昵称
     */
    private String nickName;
}
