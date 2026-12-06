package org.jeecg.modules.collection.api.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 合集内单篇内容展示对象。
 */
@Data
public class CollectionItemView implements Serializable {
    private String id;
    private String collectionId;
    /** BLOG/VIDEO */
    private String contentType;
    private String contentId;
    private Integer sortNo;
    /** 1 随合集解锁，0 保持单篇权限 */
    private Boolean unlockWithCollection;
    private String title;
    private String accessType;
    private Integer singleBuyPriceFen;
}
