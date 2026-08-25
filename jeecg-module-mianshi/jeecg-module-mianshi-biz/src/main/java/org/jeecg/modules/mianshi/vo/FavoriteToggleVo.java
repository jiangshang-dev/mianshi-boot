package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class FavoriteToggleVo {
    private boolean favorited;
    private String questionId;
}
