package org.jeecg.modules.docs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
@TableName("cd_favorite")
public class CdFavorite {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String userId;
    private String nodeId;
    private Integer sortNo;
    private Date createTime;
}
