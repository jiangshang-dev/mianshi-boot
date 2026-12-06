package org.jeecg.modules.video.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class VideoCommentVo {
    private String id;
    private String videoId;
    private Long userId;
    private String nickname;
    private String avatar;
    private String parentId;
    private String rootId;
    private String replyToNickname;
    private String content;
    private String createTime;
    private Integer likeCount;
    private Integer dislikeCount;
    private Integer myVote;
    private Integer replyCount;
    private boolean mine;
    private List<VideoCommentVo> replies = new ArrayList<>();
}
