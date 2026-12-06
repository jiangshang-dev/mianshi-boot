package org.jeecg.modules.space.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户关注博主。关注与空间会员完全解耦，关注不产生内容权限。
 */
@Data
@TableName("co_user_follow")
public class CoUserFollow implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    /** 关注者 */
    private Long userId;
    private String spaceId;
    /** 被关注博主 */
    private Long targetUserId;
    private Date createTime;
}
