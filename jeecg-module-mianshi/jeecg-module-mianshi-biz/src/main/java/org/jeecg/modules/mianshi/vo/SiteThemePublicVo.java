package org.jeecg.modules.mianshi.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * PC 站点读取的特殊主题与背景音乐。
 */
@Data
@Schema(description = "PC 站点主题与背景音乐")
public class SiteThemePublicVo {

    @Schema(description = "灰色主题当前是否生效")
    private boolean grayActive;

    @Schema(description = "主题说明")
    private String grayLabel;

    @Schema(description = "背景音乐，未开启时为 null")
    private Music music;

    @Data
    public static class Music {
        private String url;
        private String title;
        private String artist;
        private String cover;
        private boolean showPlayer;
        private boolean autoplay;
        private boolean loop;
    }
}
