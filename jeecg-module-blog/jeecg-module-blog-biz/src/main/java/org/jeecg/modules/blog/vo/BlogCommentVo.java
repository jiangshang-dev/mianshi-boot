package org.jeecg.modules.blog.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class BlogCommentVo {
    private String id;
    private String articleId;
    private Long userId;
    private String nickname;
    private String avatar;
    private String parentId;
    private String rootId;
    private String replyToNickname;
    private String content;
    private Integer status;
    private String rejectReason;
    private String hint;
    private String createTime;
    private Integer likeCount;
    private Integer dislikeCount;
    private Integer myVote;
    private Integer replyCount;
    private boolean mine;
    private String ipAddress;
    private List<BlogCommentVo> replies = new ArrayList<>();
}
