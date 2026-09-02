package org.jeecg.modules.blog.service;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.blog.mapper.CoBlogSettingMapper;
import org.jeecg.modules.blog.vo.BlogSettingVo;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BlogSettingService {

    public static final String KEY_ENABLED = "blog_enabled";
    public static final String KEY_READ_POINTS = "blog_read_points";
    public static final String KEY_READ_CAP = "blog_read_daily_cap";
    public static final String KEY_VIP_CHARS = "blog_vip_preview_chars";

    private final CoBlogSettingMapper settingMapper;

    public boolean isEnabled() {
        return isOn(KEY_ENABLED);
    }

    public void assertEnabled() {
        if (!isEnabled()) {
            throw new org.jeecg.common.exception.JeecgBootException("专栏已关闭");
        }
    }

    public BlogSettingVo getRules() {
        BlogSettingVo vo = new BlogSettingVo();
        vo.setReadPoints(intVal(KEY_READ_POINTS, 5));
        vo.setReadDailyCap(intVal(KEY_READ_CAP, 10));
        vo.setVipPreviewChars(intVal(KEY_VIP_CHARS, 400));
        return vo;
    }

    public BlogSettingVo saveRules(BlogSettingVo req) {
        if (req == null) {
            return getRules();
        }
        write(KEY_READ_POINTS, "appset_blog_pts", String.valueOf(Math.max(0, req.getReadPoints())));
        write(KEY_READ_CAP, "appset_blog_cap", String.valueOf(Math.max(0, req.getReadDailyCap())));
        write(KEY_VIP_CHARS, "appset_blog_vipn", String.valueOf(Math.max(50, req.getVipPreviewChars())));
        return getRules();
    }

    private boolean isOn(String key) {
        String value = settingMapper.findValue(key);
        if (StringUtils.isBlank(value)) {
            return true;
        }
        String trimmed = value.trim();
        return !"0".equals(trimmed) && !"false".equalsIgnoreCase(trimmed) && !"off".equalsIgnoreCase(trimmed);
    }

    private int intVal(String key, int fallback) {
        String value = settingMapper.findValue(key);
        if (StringUtils.isBlank(value)) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void write(String key, String id, String value) {
        int updated = settingMapper.updateValue(key, value);
        if (updated <= 0) {
            settingMapper.insertValue(id, key, value);
        }
    }
}
