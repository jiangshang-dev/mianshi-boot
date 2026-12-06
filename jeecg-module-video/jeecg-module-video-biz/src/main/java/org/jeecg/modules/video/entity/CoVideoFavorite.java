package org.jeecg.modules.video.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 视频收藏。
 */
@Data
@TableName("co_video_favorite")
public class CoVideoFavorite implements Serializable {
    @TableId(type = IdType.INPUT)
    private String id;
    private String videoId;
    private Long userId;
    private Date createTime;
}
