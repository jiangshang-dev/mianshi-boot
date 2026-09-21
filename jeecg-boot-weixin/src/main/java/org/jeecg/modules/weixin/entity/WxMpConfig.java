package org.jeecg.modules.weixin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wx_mp_config")
public class WxMpConfig extends JeecgEntity {
    private Integer tenantId;
    private String appId;
    private String appSecret;
}
