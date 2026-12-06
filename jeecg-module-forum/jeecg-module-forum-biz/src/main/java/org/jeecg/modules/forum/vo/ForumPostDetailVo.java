package org.jeecg.modules.forum.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.jeecg.modules.resource.api.model.PanLinkView;

import java.util.Date;
import java.util.List;

@Data
public class ForumPostDetailVo {
    @Schema(description = "帖子ID")
    private String id;
    @Schema(description = "分类ID")
    private String categoryId;
    @Schema(description = "分类名称")
    private String categoryName;
    @Schema(description = "用户ID")
    private Long userId;
    @Schema(description = "昵称")
    private String nickname;
    @Schema(description = "头像URL")
    private String avatar;
    @Schema(description = "是否会员")
    private boolean member;
    @Schema(description = "标题")
    private String title;
    @Schema(description = "标题")
    private String content;
    @Schema(description = "图片URL列表")
    private List<String> images;
    @Schema(description = "是否置顶")
    private boolean pinned;
    @Schema(description = "是否推荐")
    private boolean featured;
    @Schema(description = "是否拒绝")
    private boolean rejected;
    @Schema(description = "是否待审核")
    private boolean pending;
    @Schema(description = "拒绝提示")
    private String rejectHint;
    @Schema(description = "是否点赞")
    private boolean liked;
    @Schema(description = "是否收藏")
    private boolean favored;
    @Schema(description = "是否自己的帖子")
    private boolean mine;
    @Schema(description = "查看次数")
    private int viewCount;
    @Schema(description = "点赞次数")
    private int likeCount;
    @Schema(description = "回复次数")
    private int replyCount;
    @Schema(description = "收藏次数")
    private int favoriteCount;
    @Schema(description = "帖子积分")
    private int postPoints;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    @Schema(description = "IP地址")
    private String ipAddress;
    @Schema(description = "回复列表")
    private List<ForumReplyVo> replies;
    @Schema(description = "网盘链接，不含明文")
    private List<PanLinkView> panLinks;
}
