package org.jeecg.modules.forum.service;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.forum.mapper.CoForumSettingMapper;
import org.jeecg.modules.forum.vo.ForumSettingVo;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ForumSettingService {

    public static final String KEY_ENABLED = "forum_enabled";
    public static final String KEY_POST_POINTS = "forum_post_points";

    private final CoForumSettingMapper settingMapper;

    public boolean isEnabled() {
        String value = settingMapper.findValue(KEY_ENABLED);
        if (StringUtils.isBlank(value)) {
            return true;
        }
        String trimmed = value.trim();
        return !"0".equals(trimmed) && !"false".equalsIgnoreCase(trimmed) && !"off".equalsIgnoreCase(trimmed);
    }

    public void assertEnabled() {
        if (!isEnabled()) {
            throw new JeecgBootException("广场已关闭");
        }
    }

    public ForumSettingVo getRules() {
        ForumSettingVo vo = new ForumSettingVo();
        vo.setPostPoints(intVal(KEY_POST_POINTS, 3));
        return vo;
    }

    public ForumSettingVo saveRules(ForumSettingVo req) {
        if (req == null) {
            return getRules();
        }
        String value = String.valueOf(Math.max(0, req.getPostPoints()));
        int updated = settingMapper.updateValue(KEY_POST_POINTS, value);
        if (updated <= 0) {
            settingMapper.insertValue("appset_forum_pts", KEY_POST_POINTS, value);
        }
        return getRules();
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
}
