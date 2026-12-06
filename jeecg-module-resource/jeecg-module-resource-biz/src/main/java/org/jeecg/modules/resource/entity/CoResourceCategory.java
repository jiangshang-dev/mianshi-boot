package org.jeecg.modules.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 资源分类，两级结构，parentId=0 为一级。
 */
@Data
@TableName("co_resource_category")
public class CoResourceCategory implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String parentId;
    private String name;
    private String code;
    private String icon;
    private Integer sortNo;
    private Integer status;
    private Date createTime;
    private Date updateTime;
}
