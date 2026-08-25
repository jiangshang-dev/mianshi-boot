package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class FavoriteToggleRequest {
    private String userId;
    private String questionId;
    private String questionTitle;
}
