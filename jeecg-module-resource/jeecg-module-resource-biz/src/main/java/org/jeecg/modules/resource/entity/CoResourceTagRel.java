package org.jeecg.modules.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/**
 * 资源标签关联。
 */
@Data
@TableName("co_resource_tag_rel")
public class CoResourceTagRel implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String resourceId;
    private String tagId;
}
