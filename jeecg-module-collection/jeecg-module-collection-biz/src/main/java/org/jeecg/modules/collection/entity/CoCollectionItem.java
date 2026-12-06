package org.jeecg.modules.collection.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 合集明细。unlockWithCollection=0 时该内容保持单篇权限，可单独售卖。
 */
@Data
@TableName("co_collection_item")
public class CoCollectionItem implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String collectionId;
    /** BLOG/VIDEO */
    private String contentType;
    private String contentId;
    private Integer sortNo;
    /** 1 随合集解锁，0 保持单篇权限 */
    private Integer unlockWithCollection;
    private Date createTime;
}
