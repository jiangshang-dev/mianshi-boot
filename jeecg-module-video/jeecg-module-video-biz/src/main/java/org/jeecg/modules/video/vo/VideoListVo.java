package org.jeecg.modules.video.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 首页/视频列表卡片。
 */
@Data
public class VideoListVo implements Serializable {
    private String id;
    private String spaceId;
    private String title;
    private java.util.List<String> tags;
    private String summary;
    private String coverUrl;
    private Integer durationSec;
    private String accessType;
    private Integer viewCount;
    private Integer likeCount;
    private Integer dislikeCount;
    /** 1 展示点赞/点踩数，0 隐藏 */
    private Integer showLikeDislike;
    /** 当前用户对该视频的投票：1 赞、-1 踩、0 未投 */
    private Integer myVote;
    private Integer commentCount;
    private Integer favoriteCount;
    /** 当前用户是否已收藏 */
    private Boolean favorited;
    /** 当前用户是否已关注 UP 主 */
    private Boolean followed;
    /** UP 主粉丝数 */
    private Integer authorFollowerCount;
    private Long userId;
    private String nickname;
    private String avatar;
    private String videoUrl;
    private Date publishTime;
}
