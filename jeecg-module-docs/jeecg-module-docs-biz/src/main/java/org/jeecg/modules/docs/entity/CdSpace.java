package org.jeecg.modules.docs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.jeecg.common.system.base.entity.JeecgEntity;

/**
 * 云文档空间（我的文档库）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("cd_space")
@Schema(description = "云文档空间")
public class CdSpace extends JeecgEntity {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @Schema(description = "空间名称")
    private String spaceName;
    @Schema(description = "personal/team/wiki")
    private String spaceType;
    @Schema(description = "所有者")
    private String ownerId;
    private String icon;
    private String description;
    private Integer sortNo;
    private Integer status;
    @TableLogic
    private Integer delFlag;
    private Integer tenantId;
}
