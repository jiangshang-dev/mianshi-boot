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
@TableName("cd_bitable_view")
public class CdBitableView extends JeecgEntity {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String tableId;
    private String viewName;
    private String viewType;
    private String filterJson;
    private String sortJson;
    private String groupJson;
    private String fieldShowJson;
    private String rowHeight;
    private Integer isDefault;
    private Integer sortNo;
    @TableLogic
    private Integer delFlag;
}
