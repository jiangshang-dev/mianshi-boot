package org.jeecg.modules.mianshi.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_inbox_read")
public class CoInboxRead implements Serializable {

    @TableId(type = IdType.INPUT)
    private String id;
    private String messageId;
    private String userId;
    private Date readTime;
}
