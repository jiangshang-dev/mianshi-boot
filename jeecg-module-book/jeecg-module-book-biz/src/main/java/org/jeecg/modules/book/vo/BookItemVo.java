package org.jeecg.modules.book.vo;

import lombok.Data;

@Data
public class BookItemVo {
    private String id;
    private String categoryId;
    private String categoryName;
    private String title;
    private String subtitle;
    private String authorName;
    private String coverUrl;
    private String quoteText;
    private String tag;
    private Integer pageCount;
    private Integer viewCount;
    private Integer likeCount;
    private boolean recommend;
    private boolean featured;
    private Integer lastPage;
    private Integer percent;
    /** 阅读接口才返回文件地址，列表不带 */
    private String fileUrl;
}
