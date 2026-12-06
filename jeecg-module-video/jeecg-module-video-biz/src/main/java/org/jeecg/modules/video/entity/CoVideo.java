package org.jeecg.modules.video.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 视频。
 */
@Data
@TableName("co_video")
public class CoVideo implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String spaceId;
    private Long userId;
    private String categoryId;
    private String collectionId;
    private String title;
    private String tags;
    private String summary;
    private String coverUrl;
    /** local/minio/rustfs/alioss/s3 */
    private String storageType;
    /** 历史阿里云 VOD 视频ID */
    private String vodVideoId;
    private String objectKey;
    private String videoUrl;
    private Integer durationSec;
    private Integer previewSeconds;
    private String accessType;
    private String protectScope;
    private Integer singleBuyEnabled;
    private Integer singleBuyPriceFen;
    private String auditStatus;
    private Integer auditVersion;
    private Integer status;
    private String rejectReason;
    private Integer viewCount;
    private Integer likeCount;
    private Integer dislikeCount;
    /** 是否展示点赞/点踩数：1 展示，0 隐藏 */
    private Integer showLikeDislike;
    private Integer commentCount;
    private Integer favoriteCount;
    private Date createTime;
    private Date updateTime;
    private Date publishTime;
}
