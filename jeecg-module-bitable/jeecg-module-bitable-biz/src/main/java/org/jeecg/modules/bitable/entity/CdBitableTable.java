package org.jeecg.modules.bitable.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;
import org.jeecg.common.system.base.entity.JeecgEntity;

@Data
@Accessors(chain = true)
@TableName("cd_bitable_table")
public class CdBitableTable extends JeecgEntity {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String appId;
    private String tableName;
    private String description;
    private Integer sortNo;
    @TableLogic
    private Integer delFlag;
}
