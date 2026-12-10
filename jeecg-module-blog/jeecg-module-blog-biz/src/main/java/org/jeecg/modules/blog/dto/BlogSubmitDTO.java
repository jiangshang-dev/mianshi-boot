package org.jeecg.modules.blog.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.jeecg.modules.resource.api.model.PanLinkDTO;

import java.util.List;

@Data
@Schema(description = "用户投稿专栏")
public class BlogSubmitDTO {
    private String id;
    private String categoryId;
    private String title;
    private String summary;
    private String coverUrl;
    private String content;
    /** FREE/PLATFORM_VIP/SPACE_VIP/PAID */
    private String accessType;
    /** 付费阅读所需积分 */
    private Integer payPoints;
    /** SPACE_VIP 可阅读的套餐ID，逗号分隔；空表示不限套餐 */
    private String spacePlanIds;
    /** 网盘链接，null 表示不修改 */
    private List<PanLinkDTO> panLinks;
}
