package org.jeecg.modules.forum.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.forum.entity.CoForumPost;
import org.jeecg.modules.mall.api.PointsFacade;
import org.springframework.stereotype.Service;

/**
 * 主帖审核通过后按运营规则发积分。同一帖只发一次。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ForumPostRewardService {

    public static final String BIZ_TYPE = "forum_post";

    private final ForumSettingService settingService;
    private final PointsFacade pointsFacade;

    public void onApproved(CoForumPost post) {
        if (post == null || post.getUserId() == null || StringUtils.isBlank(post.getId())) {
            return;
        }
        if (post.getStatus() == null || post.getStatus() != CoForumPost.STATUS_PUBLIC) {
            return;
        }
        int pts = settingService.getRules().getPostPoints();
        if (pts <= 0) {
            return;
        }
        try {
            boolean ok = pointsFacade.addOnce(post.getUserId(), pts, BIZ_TYPE, post.getId(), "广场发帖");
            if (ok) {
                log.info("广场发帖积分 user={} post={} pts={}", post.getUserId(), post.getId(), pts);
            }
        } catch (Exception e) {
            log.warn("广场发帖积分失败 user={} post={}: {}", post.getUserId(), post.getId(), e.getMessage());
        }
    }
}
