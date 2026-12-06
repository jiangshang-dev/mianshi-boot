package org.jeecg.modules.video.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 视频 UP 主关注。
 */
@Data
@TableName("co_video_author_follow")
public class CoVideoAuthorFollow implements Serializable {
    @TableId(type = IdType.INPUT)
    private String id;
    private Long userId;
    private Long targetUserId;
    private Date createTime;
}
