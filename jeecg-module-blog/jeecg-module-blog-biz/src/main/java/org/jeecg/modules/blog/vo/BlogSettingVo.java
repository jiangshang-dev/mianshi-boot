package org.jeecg.modules.blog.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "专栏阅读规则")
public class BlogSettingVo {
    @Schema(description = "阅读一篇奖励积分")
    private int readPoints = 5;
    @Schema(description = "每人每天最多奖励次数")
    private int readDailyCap = 10;
    @Schema(description = "非会员 VIP 文章预览字数")
    private int vipPreviewChars = 400;
}
