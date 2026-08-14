package org.jeecg.modules.docs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
@TableName("cd_node_perm")
public class CdNodePerm {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String nodeId;
    private String principalType;
    private String principalId;
    private String permRole;
    private String createBy;
    private Date createTime;
    private String updateBy;
    private Date updateTime;
}
