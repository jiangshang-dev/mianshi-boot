package org.jeecg.modules.mianshi.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_inbox")
@Schema(description = "站内信")
public class CoInbox implements Serializable {

    public static final String ALL = "ALL";
    public static final String USERS = "USERS";

    @TableId(type = IdType.INPUT)
    private String id;
    private String title;
    private String content;
    /** ALL=全体用户 USERS=指定用户 */
    private String targetType;
    /** 逗号分隔的用户 ID，全体发送时为空 */
    private String targetUserIds;
    private String createBy;
    private Date createTime;
    private Date updateTime;
}
