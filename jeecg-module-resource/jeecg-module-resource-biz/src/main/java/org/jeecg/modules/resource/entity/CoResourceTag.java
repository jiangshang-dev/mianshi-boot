package org.jeecg.modules.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 资源标签。
 */
@Data
@TableName("co_resource_tag")
public class CoResourceTag implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String name;
    private Integer useCount;
    private Integer status;
    private Date createTime;
}
