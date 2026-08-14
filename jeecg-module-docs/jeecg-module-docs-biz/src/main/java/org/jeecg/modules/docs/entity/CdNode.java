package org.jeecg.modules.docs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.jeecg.common.system.base.entity.JeecgEntity;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * 文件树节点：文件夹、文档、多维表格等。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("cd_node")
@Schema(description = "云文档节点")
public class CdNode extends JeecgEntity {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String spaceId;
    private String parentId;
    @Schema(description = "folder/doc/bitable/...")
    private String nodeType;
    private String title;
    private String icon;
    private String coverUrl;
    private String ownerId;
    private String ownerName;
    private String ownerAvatar;
    private String bitableId;
    private String fileUrl;
    private String fileExt;
    private Long revision;
    private Integer wordCount;
    private Integer isStar;
    private Integer isExternal;
    private Integer sortNo;
    /** 1正常 2回收站 */
    private Integer status;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deleteTime;
    private String deleteBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastOpenTime;
    @TableLogic
    private Integer delFlag;
    private Integer tenantId;
}
