package com.xiaoyang.adminservice.map.domain.dto;

import lombok.Data;

/**
 * 腾讯地图服务基类
 */
@Data
public class QQMapBaseResponseDTO {

    // 状态码 0:表示成功
    private Integer status;

    // 响应消息
    private String message;

    // 请求ID
    private String request_id;
}
