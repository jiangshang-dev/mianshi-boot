package org.jeecg.modules.forum.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.forum.entity.CoForumCategory;
import org.jeecg.modules.forum.entity.CoForumPost;
import org.jeecg.modules.mall.api.PointsFacade;
import org.jeecg.modules.search.mq.SearchSyncProducer;
import org.jeecg.modules.search.util.SearchSyncMessages;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * 主帖审核通过后：同步 ES + 按运营规则发积分。同一帖积分只发一次。
 */
@Slf4j
@Service
public class ForumPostRewardService {

    public static final String BIZ_TYPE = "forum_post";

    private final ForumSettingService settingService;
    private final PointsFacade pointsFacade;
    private final CoForumCategoryService categoryService;
    private final IFdUserService userService;
    private final SearchSyncProducer searchSyncProducer;

    public ForumPostRewardService(ForumSettingService settingService,
                                  PointsFacade pointsFacade,
                                  CoForumCategoryService categoryService,
                                  IFdUserService userService,
                                  @Lazy SearchSyncProducer searchSyncProducer) {
        this.settingService = settingService;
        this.pointsFacade = pointsFacade;
        this.categoryService = categoryService;
        this.userService = userService;
        this.searchSyncProducer = searchSyncProducer;
    }

    public void onApproved(CoForumPost post) {
        if (post == null || post.getUserId() == null || StringUtils.isBlank(post.getId())) {
            return;
        }
        if (post.getStatus() == null || post.getStatus() != CoForumPost.STATUS_PUBLIC) {
            return;
        }
        // 审核通过后再入搜索索引（发帖时 pending 不会入库）
        syncSearch(post);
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

    private void syncSearch(CoForumPost post) {
        try {
            String catName = "";
            if (StringUtils.isNotBlank(post.getCategoryId())) {
                CoForumCategory cat = categoryService.getById(post.getCategoryId());
                if (cat != null) {
                    catName = StringUtils.defaultString(cat.getName());
                }
            }
            String nickname = "";
            FdUser user = userService.getById(post.getUserId());
            if (user != null) {
                nickname = StringUtils.defaultIfBlank(user.getNickname(), user.getUsername());
            }
            searchSyncProducer.sendSave(SearchSyncMessages.forum(
                    post.getId(), post.getTitle(), post.getContent(), nickname, catName, post.getStatus()));
        } catch (Exception e) {
            log.warn("广场帖审核通过后同步 ES 失败 id={} err={}", post.getId(), e.getMessage());
        }
    }
}
