package com.xiaoyang.adminservice.user.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;

@Data
public class SysUserDTO {

    /**
     * B端人员id
     */
    private Long userId;

    /**
     * 身份
     */
    private String identity;

    /**
     * 手机号
     */
    @Pattern(regexp = "^(13[0-9]|14[01456879]|15[0-35-9]|16[2567]|17[0-8]|18[0-9]|19[0-35-9])\\d{8}$", message = "⼿机号码格式不正确")
    private String phoneNumber;

    /**
     * 密码
     */
    private String password;

    /**
     * 昵称
     */
    @NotBlank(message = "昵称不能为空")
    private String nickName;

    /**
     * 状态
     */
    @NotBlank(message = "状态不能为空")
    private String status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 校验密码 是否合法
     * @return
     */
    public Boolean checkPassword() {
        if (StringUtils.isNotEmpty(this.password) && this.password.length() > 20) {
            return false;
        }
        return this.password.matches("^[a-zA-Z0-9]+$");
    }
}
