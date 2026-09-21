package org.jeecg.modules.weixin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wx_article")
public class WxArticle extends JeecgEntity {
    private Integer tenantId;
    private String title;
    private String author;
    private String digest;
    private String content;
    private String contentMd;
    private String thumbMediaId;
    private String draftMediaId;
    private Integer status;
    private String syncMessage;
}
