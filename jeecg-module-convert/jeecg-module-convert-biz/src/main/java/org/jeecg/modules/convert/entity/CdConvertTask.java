package org.jeecg.modules.convert.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
@TableName("cd_convert_task")
public class CdConvertTask {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String userId;
    private String spaceId;
    private String parentId;
    private String taskType;
    private String sourceFormat;
    private String targetFormat;
    private String nodeId;
    private String fileName;
    private String fileUrl;
    private String resultUrl;
    private String status;
    private Integer progress;
    private String errorMsg;
    private Date createTime;
    private Date updateTime;
}
