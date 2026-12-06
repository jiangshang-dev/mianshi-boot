package org.jeecg.modules.access.api.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 内容引用：contentType 取值 BLOG/FORUM/VIDEO/COLUMN/RESOURCE/COLLECTION。
 */
@Data
public class ContentRef implements Serializable {
    private String contentType;
    private String contentId;
    /** 内容所属空间，可为空 */
    private String spaceId;
    /** 内容作者用户ID，可为空 */
    private Long authorUserId;
    /** 所属合集，可为空 */
    private String collectionId;

    public static ContentRef of(String contentType, String contentId) {
        ContentRef ref = new ContentRef();
        ref.setContentType(contentType);
        ref.setContentId(contentId);
        return ref;
    }
}
