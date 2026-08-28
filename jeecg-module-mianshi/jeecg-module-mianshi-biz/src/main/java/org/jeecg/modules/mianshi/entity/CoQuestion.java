package org.jeecg.modules.mianshi.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_question")
@Schema(description = "面试题目")
public class CoQuestion implements Serializable {

    @TableId(type = IdType.INPUT)
    @Excel(name = "题目ID", width = 20)
    private String id;
    private String createBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    private String updateBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    @Excel(name = "标题", width = 40)
    private String title;
    @Excel(name = "分类ID", width = 20)
    private String categoryId;
    @Excel(name = "分类名称", width = 16)
    private String categoryName;
    /** 分类类型：技能 / 公司 / 专项，仅查询与展示 */
    @TableField(exist = false)
    private String categoryGroup;
    @Excel(name = "标签", width = 20)
    private String tags;
    @Excel(name = "难度", width = 10)
    private String difficulty;
    @Excel(name = "热门", width = 8)
    private Integer hot;
    @Excel(name = "标准答案", width = 50)
    private String content;
    @Excel(name = "面试回答", width = 50)
    private String interviewAnswer;
    @Excel(name = "知识点", width = 24)
    private String knowledgePoints;
    @Excel(name = "B站视频", width = 40)
    private String bilibiliUrls;
    @Excel(name = "浏览", width = 8)
    private Integer viewCount;
    @Excel(name = "状态", width = 8)
    private Integer status;
}
