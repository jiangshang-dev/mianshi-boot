package org.jeecg.modules.search.util;

import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.search.dto.SearchSyncMessage;

/**
 * 组装搜索同步消息的小工具（各业务模块 CRUD 后调用）
 */
public final class SearchSyncMessages {

    private SearchSyncMessages() {
    }

    /**
     * 题目 SAVE 消息
     */
    public static SearchSyncMessage question(String id, String title, String content, String tags,
                                             String categoryName, Integer status) {
        SearchSyncMessage m = base(SearchSyncMessage.TYPE_QUESTION, id, title, status);
        m.setSummary(trim(content, 200));
        m.setTags(tags);
        m.setCategoryName(categoryName);
        return m;
    }

    /**
     * 图书 SAVE 消息
     */
    public static SearchSyncMessage book(String id, String title, String subtitle, String author,
                                         String categoryName, String coverUrl, String tag, Integer status) {
        SearchSyncMessage m = base(SearchSyncMessage.TYPE_BOOK, id, title, status);
        m.setSummary(StringUtils.defaultIfBlank(subtitle, tag));
        m.setAuthorName(author);
        m.setCategoryName(categoryName);
        m.setCoverUrl(coverUrl);
        m.setTags(tag);
        return m;
    }

    /**
     * 专栏 SAVE 消息
     */
    public static SearchSyncMessage blog(String id, String title, String summary, String author,
                                         String categoryName, String coverUrl, Integer status) {
        SearchSyncMessage m = base(SearchSyncMessage.TYPE_BLOG, id, title, status);
        m.setSummary(trim(summary, 200));
        m.setAuthorName(author);
        m.setCategoryName(categoryName);
        m.setCoverUrl(coverUrl);
        return m;
    }

    /**
     * 广场 SAVE 消息
     */
    public static SearchSyncMessage forum(String id, String title, String content, String nickname,
                                          String categoryName, Integer status) {
        SearchSyncMessage m = base(SearchSyncMessage.TYPE_FORUM, id, title, status);
        m.setSummary(trim(content, 200));
        m.setAuthorName(nickname);
        m.setCategoryName(categoryName);
        return m;
    }

    private static SearchSyncMessage base(String type, String id, String title, Integer status) {
        SearchSyncMessage m = new SearchSyncMessage();
        m.setBizType(type);
        m.setId(id);
        m.setTitle(title);
        m.setStatus(status);
        return m;
    }

    private static String trim(String text, int max) {
        if (StringUtils.isBlank(text)) {
            return "";
        }
        String t = text.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }
}
