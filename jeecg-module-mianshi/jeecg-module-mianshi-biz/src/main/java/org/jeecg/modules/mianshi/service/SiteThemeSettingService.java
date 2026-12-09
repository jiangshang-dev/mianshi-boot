package org.jeecg.modules.mianshi.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mianshi.mapper.CoSiteThemeSettingMapper;
import org.jeecg.modules.mianshi.vo.SiteThemePublicVo;
import org.jeecg.modules.mianshi.vo.SiteThemeSettingVo;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 站点特殊日子灰色主题与背景音乐配置（存于 co_app_setting）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SiteThemeSettingService {

    private static final String K_GRAY_ENABLED = "site_gray_enabled";
    private static final String K_GRAY_START = "site_gray_start";
    private static final String K_GRAY_END = "site_gray_end";
    private static final String K_GRAY_LABEL = "site_gray_label";
    private static final String K_MUSIC_ENABLED = "site_music_enabled";
    private static final String K_MUSIC_URL = "site_music_url";
    private static final String K_MUSIC_TITLE = "site_music_title";
    private static final String K_MUSIC_ARTIST = "site_music_artist";
    private static final String K_MUSIC_COVER = "site_music_cover";
    private static final String K_MUSIC_SHOW = "site_music_show_player";
    private static final String K_MUSIC_AUTOPLAY = "site_music_autoplay";
    private static final String K_MUSIC_LOOP = "site_music_loop";

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final CoSiteThemeSettingMapper settingMapper;

    public SiteThemeSettingVo getSetting() {
        SiteThemeSettingVo vo = new SiteThemeSettingVo();
        vo.setGrayEnabled(boolVal(K_GRAY_ENABLED, false));
        vo.setGrayStart(strVal(K_GRAY_START));
        vo.setGrayEnd(strVal(K_GRAY_END));
        vo.setGrayLabel(strVal(K_GRAY_LABEL));
        vo.setMusicEnabled(boolVal(K_MUSIC_ENABLED, false));
        vo.setMusicUrl(strVal(K_MUSIC_URL));
        vo.setMusicTitle(strVal(K_MUSIC_TITLE));
        vo.setMusicArtist(strVal(K_MUSIC_ARTIST));
        vo.setMusicCover(strVal(K_MUSIC_COVER));
        vo.setMusicShowPlayer(boolVal(K_MUSIC_SHOW, true));
        vo.setMusicAutoplay(boolVal(K_MUSIC_AUTOPLAY, false));
        vo.setMusicLoop(boolVal(K_MUSIC_LOOP, true));
        return vo;
    }

    public SiteThemeSettingVo save(SiteThemeSettingVo req) {
        if (req == null) {
            return getSetting();
        }
        write(K_GRAY_ENABLED, "appset_site_gray", req.isGrayEnabled() ? "1" : "0");
        write(K_GRAY_START, "appset_site_gray_s", StringUtils.trimToEmpty(req.getGrayStart()));
        write(K_GRAY_END, "appset_site_gray_e", StringUtils.trimToEmpty(req.getGrayEnd()));
        write(K_GRAY_LABEL, "appset_site_gray_l", StringUtils.trimToEmpty(req.getGrayLabel()));
        write(K_MUSIC_ENABLED, "appset_site_music", req.isMusicEnabled() ? "1" : "0");
        write(K_MUSIC_URL, "appset_site_music_u", StringUtils.trimToEmpty(req.getMusicUrl()));
        write(K_MUSIC_TITLE, "appset_site_music_t", StringUtils.trimToEmpty(req.getMusicTitle()));
        write(K_MUSIC_ARTIST, "appset_site_music_a", StringUtils.trimToEmpty(req.getMusicArtist()));
        write(K_MUSIC_COVER, "appset_site_music_c", StringUtils.trimToEmpty(req.getMusicCover()));
        write(K_MUSIC_SHOW, "appset_site_music_s", req.isMusicShowPlayer() ? "1" : "0");
        write(K_MUSIC_AUTOPLAY, "appset_site_music_p", req.isMusicAutoplay() ? "1" : "0");
        write(K_MUSIC_LOOP, "appset_site_music_l", req.isMusicLoop() ? "1" : "0");
        log.info("更新站点主题配置 gray={} music={} show={} autoplay={}",
                req.isGrayEnabled(), req.isMusicEnabled(), req.isMusicShowPlayer(), req.isMusicAutoplay());
        return getSetting();
    }

    /** PC 站点读取：计算灰色主题是否处于生效时间段。 */
    public SiteThemePublicVo publicSetting() {
        SiteThemeSettingVo setting = getSetting();
        SiteThemePublicVo vo = new SiteThemePublicVo();
        vo.setGrayActive(isGrayActive(setting));
        vo.setGrayLabel(setting.getGrayLabel());
        if (setting.isMusicEnabled() && StringUtils.isNotBlank(setting.getMusicUrl())) {
            SiteThemePublicVo.Music music = new SiteThemePublicVo.Music();
            music.setUrl(setting.getMusicUrl());
            music.setTitle(StringUtils.defaultIfBlank(setting.getMusicTitle(), "背景音乐"));
            music.setArtist(StringUtils.defaultString(setting.getMusicArtist()));
            music.setCover(StringUtils.defaultString(setting.getMusicCover()));
            music.setShowPlayer(setting.isMusicShowPlayer());
            music.setAutoplay(setting.isMusicAutoplay());
            music.setLoop(setting.isMusicLoop());
            vo.setMusic(music);
        }
        return vo;
    }

    private boolean isGrayActive(SiteThemeSettingVo setting) {
        if (!setting.isGrayEnabled()) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = parse(setting.getGrayStart(), false);
        LocalDateTime end = parse(setting.getGrayEnd(), true);
        if (start != null && now.isBefore(start)) {
            return false;
        }
        return end == null || !now.isAfter(end);
    }

    private LocalDateTime parse(String value, boolean endOfDay) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        String text = value.trim();
        try {
            if (text.length() <= 10) {
                return LocalDateTime.of(java.time.LocalDate.parse(text, DATE),
                        endOfDay ? java.time.LocalTime.of(23, 59, 59) : java.time.LocalTime.MIN);
            }
            return LocalDateTime.parse(text.replace('T', ' '), DATE_TIME);
        } catch (Exception e) {
            log.warn("站点主题时间格式不正确: {}", value);
            return null;
        }
    }

    private String strVal(String key) {
        return StringUtils.defaultString(settingMapper.findValue(key));
    }

    private boolean boolVal(String key, boolean fallback) {
        String value = settingMapper.findValue(key);
        if (StringUtils.isBlank(value)) {
            return fallback;
        }
        String trimmed = value.trim();
        return !"0".equals(trimmed) && !"false".equalsIgnoreCase(trimmed) && !"off".equalsIgnoreCase(trimmed);
    }

    private void write(String key, String id, String value) {
        int updated = settingMapper.updateValue(key, value);
        if (updated <= 0) {
            settingMapper.insertValue(id, key, value);
        }
    }
}
