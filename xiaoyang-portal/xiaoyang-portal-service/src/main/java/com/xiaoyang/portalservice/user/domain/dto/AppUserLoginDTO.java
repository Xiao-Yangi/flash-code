package com.xiaoyang.portalservice.user.domain.dto;

import com.xiaoyang.commonsecurity.domain.dto.LoginUserDTO;
import lombok.Data;

@Data
public class AppUserLoginDTO extends LoginUserDTO {

    /**
     * 用户头像
     */
    private String avatar;

    /**
     * 昵称
     */
    private String nickName;
}
