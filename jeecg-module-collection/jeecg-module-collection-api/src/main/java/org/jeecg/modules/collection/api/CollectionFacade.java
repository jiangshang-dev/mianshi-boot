package org.jeecg.modules.collection.api;

import org.jeecg.modules.collection.api.model.CollectionItemView;
import org.jeecg.modules.collection.api.model.CollectionView;

import java.util.List;

/**
 * 博客/视频合集能力。
 * 合集支持整合集定价售卖；合集内单篇可保留单独定价，两种购买方式并存。
 */
public interface CollectionFacade {

    CollectionView detail(Long userId, String collectionId);

    List<CollectionItemView> items(Long userId, String collectionId);

    /** 绑定内容到合集，unlockWithCollection=false 时保留单篇权限 */
    void bindItem(String collectionId, String contentType, String contentId, boolean unlockWithCollection);

    /** 用户是否已通过合集获得解锁 */
    boolean isUnlockedByCollection(Long userId, String collectionId);
}
