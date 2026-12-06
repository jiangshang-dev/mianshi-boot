package org.jeecg.modules.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 导航网站分类。
 */
@Data
@TableName("co_nav_category")
public class CoNavCategory implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String name;
    private String icon;
    private Integer sortNo;
    private Integer status;
    private Date createTime;
    private Date updateTime;
}
