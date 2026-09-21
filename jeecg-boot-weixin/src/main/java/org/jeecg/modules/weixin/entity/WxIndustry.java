package org.jeecg.modules.weixin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wx_industry")
public class WxIndustry extends JeecgEntity {
    private Integer tenantId;
    private String name;
    private Integer sortNum;
}
