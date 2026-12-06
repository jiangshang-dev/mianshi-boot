package org.jeecg.modules.resource.api.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 资源展示对象。panUrl/panCode 仅解锁接口返回，详情接口始终为空。
 */
@Data
public class ResourceView implements Serializable {
    private String id;
    private String spaceId;
    private Long userId;
    private String title;
    /** PAN/FILE/VIDEO */
    private String resourceType;
    private String categoryId;
    /** BAIDU/QUARK/ALIYUN/OTHER */
    private String panType;
    private String description;
    /** FREE/PLATFORM_VIP/SPACE_VIP */
    private String accessType;
    private Integer singleBuyPriceFen;
    /** 是否存在网盘链接，列表只返回布尔标识 */
    private Boolean hasPanLink;
    /** 当前用户是否已解锁 */
    private Boolean unlocked;
}
