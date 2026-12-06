package org.jeecg.modules.resource.api.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 网盘链接发布参数（由博客/论坛发布接口传入）。
 */
@Data
public class PanLinkDTO implements Serializable {
    /** BAIDU/QUARK/ALIYUN/OTHER */
    private String panType;
    /** 网盘分享地址 */
    private String url;
    /** 提取码，可为空 */
    private String code;
    /** FREE/PLATFORM_VIP/SPACE_VIP */
    private String accessType;
}
