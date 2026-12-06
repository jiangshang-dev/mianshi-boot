package org.jeecg.modules.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 导航站点。
 */
@Data
@TableName("co_nav_site")
public class CoNavSite implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String categoryId;
    private String name;
    private String url;
    private String icon;
    private String description;
    private Integer sortNo;
    private Integer status;
    private Date createTime;
    private Date updateTime;
    /** 列表展示用，非数据库字段 */
    @TableField(exist = false)
    private String categoryName;
}
