package org.jeecg.modules.docs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;
import org.jeecg.common.system.base.entity.JeecgEntity;

@Data
@Accessors(chain = true)
@TableName("cd_template")
public class CdTemplate extends JeecgEntity {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String tplCode;
    private String tplName;
    private String nodeType;
    private String category;
    private String coverUrl;
    private String description;
    private String payloadJson;
    private Integer sortNo;
    private Integer status;
    @TableLogic
    private Integer delFlag;
}
