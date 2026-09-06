package org.jeecg.modules.mianshi.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CommentAppVo {
    private String id;
    private String questionId;
    private String userId;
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
    /** 当前用户：1赞 -1踩 0未表态 */
    private Integer myVote;
    private Integer replyCount;
    private String ipAddress;
    private List<CommentAppVo> replies = new ArrayList<>();
}
