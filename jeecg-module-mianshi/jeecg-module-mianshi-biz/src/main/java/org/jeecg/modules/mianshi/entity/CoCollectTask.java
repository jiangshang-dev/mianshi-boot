package org.jeecg.modules.mianshi.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_collect_task")
@Schema(description = "题库智能采集任务")
public class CoCollectTask implements Serializable {

    public static final String RUNNING = "running";
    public static final String SUCCESS = "success";
    public static final String FAIL = "fail";

    @TableId(type = IdType.INPUT)
    private String id;
    private String createBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    private String updateBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    @Schema(description = "分区编码，如 技能/公司/专项")
    private String groupName;
    private String categoryId;
    private String categoryName;
    @Schema(description = "逗号分隔：github,leetcode,nowcoder,csdn")
    private String sources;
    private String keyword;
    private Integer limitNum;
    @Schema(description = "入库状态：0 下架 1 发布")
    private Integer publishStatus;
    @Schema(description = "running / success / fail")
    private String status;
    private Integer rawCount;
    private Integer insertedCount;
    private Integer skippedCount;
    private String message;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startedAt;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date finishedAt;

    // 是否本进程正在跑，不入库
    @TableField(exist = false)
    private Boolean alive;
}
