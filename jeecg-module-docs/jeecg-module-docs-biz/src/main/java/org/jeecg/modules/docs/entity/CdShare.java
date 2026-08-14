package org.jeecg.modules.docs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
@TableName("cd_share")
public class CdShare {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String nodeId;
    private String shareToken;
    private String sharePerm;
    private Integer needLogin;
    private String password;
    private Date expireTime;
    private Integer enableFlag;
    private Integer viewCount;
    private String createBy;
    private Date createTime;
    private String updateBy;
    private Date updateTime;
    @TableLogic
    private Integer delFlag;
}
