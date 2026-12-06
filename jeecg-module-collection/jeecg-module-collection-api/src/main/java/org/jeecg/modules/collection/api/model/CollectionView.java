package org.jeecg.modules.collection.api.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 合集详情展示对象。
 */
@Data
public class CollectionView implements Serializable {
    private String id;
    private String spaceId;
    private Long userId;
    /** BLOG/VIDEO */
    private String collectionType;
    private String title;
    private String summary;
    private String coverUrl;
    private String accessType;
    private Boolean singleBuyEnabled;
    private Integer singleBuyPriceFen;
    private Integer itemCount;
    /** 当前用户是否已购买该合集 */
    private Boolean purchased;
}
