package com.xiaoyang.adminservice.user.domain.dto;

import com.xiaoyang.commonsecurity.domain.dto.LoginUserDTO;
import lombok.Data;

@Data
public class SysUserLoginDTO extends LoginUserDTO {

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
