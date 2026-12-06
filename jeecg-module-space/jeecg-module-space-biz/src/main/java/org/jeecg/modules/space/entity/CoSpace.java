package org.jeecg.modules.space.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 博主空间。
 */
@Data
@TableName("co_space")
public class CoSpace implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private Long userId;
    private String name;
    private String avatar;
    private String coverUrl;
    private String intro;
    private String announcement;
    /** 0 未开通 / 1 正常 / 2 平台停用 */
    private Integer memberEnabled;
    /** 0 未申请 / 1 审核中 / 2 通过 / 3 驳回 */
    private Integer memberApplyStatus;
    private String memberApplyReason;
    private String memberAuditReason;
    private Date memberApplyTime;
    private String memberAuditBy;
    private Date memberAuditTime;
    private Integer showBlog;
    private Integer showForum;
    private Integer showResource;
    private Integer showVideo;
    private Integer showColumn;
    private Integer followerCount;
    private Integer blogCount;
    private Integer postCount;
    private Integer resourceCount;
    private Integer status;
    private Date createTime;
    private Date updateTime;
}
