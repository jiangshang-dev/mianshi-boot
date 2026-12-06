package org.jeecg.modules.video.dto;

import lombok.Data;

/**
 * 前台 UP 主投稿视频。
 */
@Data
public class VideoSubmitDTO {
    private String title;
    private java.util.List<String> tags;
    private String summary;
    private String coverUrl;
    private String videoUrl;
    private String objectKey;
    private String storageType;
    private Integer durationSec;
    /** FREE/PLATFORM_VIP/SPACE_VIP */
    private String accessType;
    private Integer showLikeDislike;
}
