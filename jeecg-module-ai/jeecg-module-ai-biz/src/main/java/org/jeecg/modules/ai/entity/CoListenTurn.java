package org.jeecg.modules.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_listen_turn")
@Schema(description = "AI辅助面试回合")
public class CoListenTurn implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String createBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    private String updateBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    private String sessionId;
    private String userId;
    private String turnId;
    private Integer seq;
    private String questionText;
    private String answerText;
    /** bank / llm */
    private String source;
    private String questionId;
    private Double matchScore;
    private Integer latencyMs;
    /** ok / rejected / quota / error */
    private String status;
    /** 面试官原声 mp3，候选人回答时不录音 */
    private String audioUrl;
    /** 原声时长，毫秒 */
    private Integer audioMs;
}
