package org.jeecg.modules.weixin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wx_template")
public class WxTemplate extends JeecgEntity {
    private Integer tenantId;
    private String industry;
    private String name;
    private String title;
    private String digest;
    private String contentMd;
    private Integer sortNum;
    /** 1 启用，可被写草稿引用；0 停用 */
    private Integer status;
}
