package org.jeecg.modules.forum.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class ForumPostDetailVo {
    private String id;
    private String categoryId;
    private String categoryName;
    private Long userId;
    private String nickname;
    private String avatar;
    private boolean member;
    private String title;
    private String content;
    private List<String> images;
    private boolean pinned;
    private boolean featured;
    private boolean rejected;
    private boolean pending;
    private String rejectHint;
    private boolean liked;
    private boolean favored;
    private boolean mine;
    private int viewCount;
    private int likeCount;
    private int replyCount;
    private int favoriteCount;
    private int postPoints;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    private String ipAddress;
    private List<ForumReplyVo> replies;
}
