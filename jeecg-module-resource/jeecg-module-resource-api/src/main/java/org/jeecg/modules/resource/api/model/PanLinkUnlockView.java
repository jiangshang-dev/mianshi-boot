package org.jeecg.modules.resource.api.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 解锁后的网盘链接明文，仅在鉴权通过后返回。
 */
@Data
public class PanLinkUnlockView implements Serializable {
    private String resourceId;
    private String panType;
    private String url;
    private String code;
    private String accessType;
}
