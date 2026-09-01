package org.jeecg.modules.member.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "某一场景的 AI 额度")
public class MemberQuotaVO {
    private String scene;
    private String periodKey;
    private int used;
    private int limit;
    private int remain;
    private boolean unlimited;
    private boolean member;
}
