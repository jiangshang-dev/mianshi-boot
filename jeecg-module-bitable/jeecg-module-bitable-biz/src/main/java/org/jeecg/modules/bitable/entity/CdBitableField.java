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
@TableName("cd_bitable_field")
public class CdBitableField extends JeecgEntity {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String tableId;
    private String fieldName;
    private String fieldKey;
    private String fieldType;
    private Integer isPrimary;
    private Integer isHidden;
    private String optionsJson;
    private String formatJson;
    private Integer sortNo;
    @TableLogic
    private Integer delFlag;
}
