package org.jeecg.modules.video.vo;

import lombok.Data;

@Data
public class VideoToggleVo {
    private boolean on;
    private int count;
    /** 关注接口返回：UP 主粉丝数 */
    private int followerCount;
}
