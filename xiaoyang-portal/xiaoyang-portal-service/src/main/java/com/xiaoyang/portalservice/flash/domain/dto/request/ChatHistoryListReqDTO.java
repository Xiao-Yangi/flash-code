package com.xiaoyang.portalservice.flash.domain.dto.request;

import com.xiaoyang.commondomain.domain.dto.BasePageReqDTO;
import lombok.Data;

import java.io.Serializable;

@Data
public class ChatHistoryListReqDTO extends BasePageReqDTO implements Serializable {

    /**
     * 应用的主键Id
     */
    private Long appId;
}
