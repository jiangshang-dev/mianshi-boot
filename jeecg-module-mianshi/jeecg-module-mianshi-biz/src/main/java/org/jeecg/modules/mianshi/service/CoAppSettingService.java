package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mianshi.entity.CoAppSetting;
import org.jeecg.modules.mianshi.mapper.CoAppSettingMapper;
import org.jeecg.modules.mianshi.vo.AppFeatureVo;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
public class CoAppSettingService extends ServiceImpl<CoAppSettingMapper, CoAppSetting> {

    public static final String KEY_COMMENT = "comment_enabled";
    public static final String KEY_QUESTION_AI = "question_ai_enabled";
    public static final String KEY_INTERVIEW_AI = "interview_ai_enabled";
    public static final String KEY_MEMBER = "member_enabled";
    public static final String KEY_BLOG = "blog_enabled";
    public static final String KEY_FORUM = "forum_enabled";
    public static final String KEY_LISTEN_AI = "listen_ai_enabled";
    public static final String CLOSED_MSG = "评论区已关闭";

    public AppFeatureVo getFeatures() {
        AppFeatureVo vo = new AppFeatureVo();
        vo.setCommentEnabled(isOn(KEY_COMMENT));
        vo.setQuestionAiEnabled(isOn(KEY_QUESTION_AI));
        vo.setInterviewAiEnabled(isOn(KEY_INTERVIEW_AI));
        vo.setMemberEnabled(isOn(KEY_MEMBER));
        vo.setBlogEnabled(isOn(KEY_BLOG));
        vo.setForumEnabled(isOn(KEY_FORUM));
        vo.setListenAiEnabled(isOn(KEY_LISTEN_AI));
        return vo;
    }

    public boolean isCommentEnabled() {
        return isOn(KEY_COMMENT);
    }

    public boolean isBlogEnabled() {
        return isOn(KEY_BLOG);
    }

    public boolean isForumEnabled() {
        return isOn(KEY_FORUM);
    }

    public AppFeatureVo saveFeatures(AppFeatureVo req) {
        if (req == null) {
            return getFeatures();
        }
        write(KEY_COMMENT, "appset_comment", req.isCommentEnabled());
        write(KEY_QUESTION_AI, "appset_qai", req.isQuestionAiEnabled());
        write(KEY_INTERVIEW_AI, "appset_ivai", req.isInterviewAiEnabled());
        write(KEY_MEMBER, "appset_member", req.isMemberEnabled());
        write(KEY_BLOG, "appset_blog", req.isBlogEnabled());
        write(KEY_FORUM, "appset_forum", req.isForumEnabled());
        write(KEY_LISTEN_AI, "appset_listen", req.isListenAiEnabled());
        return getFeatures();
    }

    public void assertCommentOpen() {
        if (!isCommentEnabled()) {
            throw new IllegalStateException(CLOSED_MSG);
        }
    }

    private boolean isOn(String key) {
        CoAppSetting row = findByKey(key);
        if (row == null || StringUtils.isBlank(row.getSettingValue())) {
            return true;
        }
        String value = row.getSettingValue().trim();
        return !"0".equals(value) && !"false".equalsIgnoreCase(value) && !"off".equalsIgnoreCase(value);
    }

    private void write(String key, String id, boolean enabled) {
        CoAppSetting row = findByKey(key);
        if (row == null) {
            row = new CoAppSetting();
            row.setId(id);
            row.setSettingKey(key);
        }
        row.setSettingValue(enabled ? "1" : "0");
        row.setUpdateTime(new Date());
        saveOrUpdate(row);
    }

    private CoAppSetting findByKey(String key) {
        return getOne(new LambdaQueryWrapper<CoAppSetting>()
                .eq(CoAppSetting::getSettingKey, key)
                .last("limit 1"), false);
    }
}
