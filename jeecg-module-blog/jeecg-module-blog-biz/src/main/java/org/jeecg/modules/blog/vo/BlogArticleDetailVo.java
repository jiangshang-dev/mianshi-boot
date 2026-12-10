package org.jeecg.modules.blog.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.jeecg.modules.resource.api.model.PanLinkView;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;
import java.util.List;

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
    /** 空间会员专享未开通 */
    private boolean spaceVipLocked;
    /** 空间会员可读套餐ID，逗号分隔，空表示不限 */
    private String spacePlanIds;
    /** FREE/PLATFORM_VIP/SPACE_VIP/PAID */
    private String accessType;
    private int payPoints;
    /** 付费内容未解锁 */
    private boolean payLocked;
    /** 当前用户是否已解锁付费内容 */
    private boolean unlocked;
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
    /** 网盘链接，仅返回类型与权限，不含明文 */
    private List<PanLinkView> panLinks;
}
