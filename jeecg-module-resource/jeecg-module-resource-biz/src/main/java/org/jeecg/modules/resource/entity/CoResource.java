package org.jeecg.modules.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 统一资源。网盘地址与提取码只存密文。
 */
@Data
@TableName("co_resource")
public class CoResource implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String spaceId;
    private Long userId;
    private String title;
    /** PAN/FILE/VIDEO */
    private String resourceType;
    private String categoryId;
    /** BAIDU/QUARK/ALIYUN/OTHER */
    private String panType;
    private String panUrlCipher;
    private String panCodeCipher;
    private String fileUrl;
    private String description;
    /** FREE/PLATFORM_VIP/SPACE_VIP */
    private String accessType;
    private Integer singleBuyPriceFen;
    private String auditStatus;
    private Integer auditVersion;
    private Integer status;
    private String rejectReason;
    private Integer viewCount;
    private Integer grantCount;
    private Date createTime;
    private Date updateTime;
}
