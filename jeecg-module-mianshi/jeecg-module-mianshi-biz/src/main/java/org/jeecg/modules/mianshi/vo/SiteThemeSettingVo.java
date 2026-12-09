package org.jeecg.modules.mianshi.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 站点特殊主题 / 背景音乐配置。
 */
@Data
@Schema(description = "站点特殊主题与背景音乐")
public class SiteThemeSettingVo {

    @Schema(description = "是否开启灰色主题")
    private boolean grayEnabled;

    @Schema(description = "开始时间 yyyy-MM-dd HH:mm:ss，为空表示立即生效")
    private String grayStart;

    @Schema(description = "结束时间 yyyy-MM-dd HH:mm:ss，为空表示一直生效")
    private String grayEnd;

    @Schema(description = "主题说明，如：国家公祭日")
    private String grayLabel;

    @Schema(description = "是否开启背景音乐")
    private boolean musicEnabled;

    @Schema(description = "音乐文件地址")
    private String musicUrl;

    @Schema(description = "音乐标题")
    private String musicTitle;

    @Schema(description = "歌手")
    private String musicArtist;

    @Schema(description = "封面图片地址")
    private String musicCover;

    @Schema(description = "是否显示播放器：true 显示，false 隐藏")
    private boolean musicShowPlayer = true;

    @Schema(description = "是否自动播放")
    private boolean musicAutoplay;

    @Schema(description = "是否循环播放")
    private boolean musicLoop = true;
}
