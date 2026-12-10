package org.jeecg.modules.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户自定义导航站点，按 userId 隔离。
 */
@Data
@TableName("co_nav_user_site")
public class CoNavUserSite implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private Long userId;

    private String name;

    private String url;

    private String icon;

    private String description;

    private Integer sortNo;

    private Date createTime;

    private Date updateTime;
}
