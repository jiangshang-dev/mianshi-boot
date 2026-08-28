package org.jeecg.modules.mianshi.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_app_setting")
public class CoAppSetting implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String settingKey;
    private String settingValue;
    private Date updateTime;
}
