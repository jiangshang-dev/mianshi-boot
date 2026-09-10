package org.jeecg.modules.blog.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

@Data
public class BlogArticleDetailVo {
    private String id;
    private String categoryId;
    private String categoryName;
    private String title;
    private String summary;
    private String coverUrl;
    private String content;
    private String authorName;
    private String authorUserId;
    private Integer status;
    private String rejectReason;
    private boolean vipOnly;
    private boolean vipLocked;
    private boolean liked;
    private boolean favored;
    private int viewCount;
    private int likeCount;
    private int commentCount;
    private int favoriteCount;
    private int readPoints;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date publishTime;
    private String ipAddress;
}
