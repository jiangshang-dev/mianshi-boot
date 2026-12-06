package org.jeecg.modules.access.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 内容授权/单独购买。会员身份不写本表，避免会员过期后残留脏授权。
 */
@Data
@TableName("co_content_grant")
public class CoContentGrant implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private Long userId;
    /** BLOG/FORUM/VIDEO/COLUMN/RESOURCE/COLLECTION */
    private String contentType;
    private String contentId;
    private String spaceId;
    /** SINGLE_BUY/ADMIN/SPACE_VIP/PLATFORM_VIP */
    private String grantType;
    private String orderId;
    private Date startTime;
    /** NULL 表示永久 */
    private Date endTime;
    /** 1 有效 / 2 已撤销 */
    private Integer status;
    private String remark;
    private Date createTime;
    private Date updateTime;
}
