package org.jeecg.modules.collection.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 博客/视频合集。
 */
@Data
@TableName("co_collection")
public class CoCollection implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String spaceId;
    private Long userId;
    /** BLOG/VIDEO */
    private String collectionType;
    private String title;
    private String summary;
    private String coverUrl;
    private String accessType;
    private Integer singleBuyEnabled;
    private Integer singleBuyPriceFen;
    private Integer itemCount;
    private Integer sortNo;
    private Integer status;
    private String auditStatus;
    private Integer auditVersion;
    private String rejectReason;
    private Date createTime;
    private Date updateTime;
    private Date publishTime;
}
