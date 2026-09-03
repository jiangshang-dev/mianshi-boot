package org.jeecg.modules.forum.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.base.moderation.AliyunContentModerationService;
import org.jeecg.modules.base.moderation.ContentAuditMessage;
import org.jeecg.modules.base.moderation.ContentAuditPublisher;
import org.jeecg.modules.base.moderation.ModerationResult;
import org.jeecg.modules.forum.dto.ForumPostCreateDTO;
import org.jeecg.modules.forum.dto.ForumReplyCreateDTO;
import org.jeecg.modules.forum.entity.CoForumCategory;
import org.jeecg.modules.forum.entity.CoForumFavorite;
import org.jeecg.modules.forum.entity.CoForumLike;
import org.jeecg.modules.forum.entity.CoForumPost;
import org.jeecg.modules.forum.entity.CoForumReply;
import org.jeecg.modules.forum.mapper.CoForumPostMapper;
import org.jeecg.modules.forum.mapper.CoForumReplyMapper;
import org.jeecg.modules.forum.util.ForumIds;
import org.jeecg.modules.forum.vo.ForumCategoryVo;
import org.jeecg.modules.forum.vo.ForumPostDetailVo;
import org.jeecg.modules.forum.vo.ForumPostListVo;
import org.jeecg.modules.forum.vo.ForumReplyVo;
import org.jeecg.modules.forum.vo.ForumSettingVo;
import org.jeecg.modules.forum.vo.ForumToggleVo;
import org.jeecg.modules.mall.api.PointsFacade;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ForumAppService {

    private static final int MAX_TITLE = 80;
    private static final int MAX_POST = 4000;
    private static final int MAX_REPLY = 2000;

    private final ForumSettingService settingService;
    private final ForumUserGuardService guardService;
    private final CoForumCategoryService categoryService;
    private final CoForumPostService postService;
    private final CoForumPostMapper postMapper;
    private final CoForumReplyService replyService;
    private final CoForumReplyMapper replyMapper;
    private final CoForumLikeService likeService;
    private final CoForumFavoriteService favoriteService;
    private final IFdUserService userService;
    private final AliyunContentModerationService moderationService;
    private final ContentAuditPublisher contentAuditPublisher;
    private final ObjectProvider<PointsFacade> pointsFacade;

    public List<ForumCategoryVo> categories() {
        settingService.assertEnabled();
        List<CoForumCategory> rows = categoryService.lambdaQuery()
                .eq(CoForumCategory::getStatus, 1)
                .orderByAsc(CoForumCategory::getSortNo)
                .list();
        List<ForumCategoryVo> list = new ArrayList<>();
        for (CoForumCategory row : rows) {
            ForumCategoryVo vo = new ForumCategoryVo();
            vo.setId(row.getId());
            vo.setName(row.getName());
            vo.setIcon(row.getIcon());
            list.add(vo);
        }
        return list;
    }

    public IPage<ForumPostListVo> posts(String categoryId, Integer pageNo, Integer pageSize, String sort,
                                        String keyword, String authorization) {
        settingService.assertEnabled();
        FdUser me = optionalUser(authorization);
        int no = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 50);
        LambdaQueryWrapper<CoForumPost> qw = new LambdaQueryWrapper<CoForumPost>();
        if (StringUtils.isNotBlank(categoryId) && !"all".equals(categoryId)) {
            qw.eq(CoForumPost::getCategoryId, categoryId);
        }
        if (StringUtils.isNotBlank(keyword)) {
            String kw = keyword.trim();
            qw.and(w -> w.like(CoForumPost::getTitle, kw).or().like(CoForumPost::getContent, kw));
        }
        qw.and(w -> {
            w.eq(CoForumPost::getStatus, CoForumPost.STATUS_PUBLIC);
            if (me != null) {
                w.or(inner -> inner.eq(CoForumPost::getUserId, me.getId())
                        .in(CoForumPost::getStatus, CoForumPost.STATUS_REJECTED, CoForumPost.STATUS_PENDING));
            }
        });
        qw.orderByDesc(CoForumPost::getPinned);
        if ("hot".equals(sort)) {
            qw.orderByDesc(CoForumPost::getLikeCount)
                    .orderByDesc(CoForumPost::getReplyCount)
                    .orderByDesc(CoForumPost::getCreateTime);
        } else {
            qw.orderByDesc(CoForumPost::getLastReplyTime)
                    .orderByDesc(CoForumPost::getCreateTime);
        }
        IPage<CoForumPost> page = postService.page(new Page<>(no, size), qw);
        Map<String, String> catNames = categoryNames();
        Map<Long, FdUser> users = loadUsers(page.getRecords());
        Page<ForumPostListVo> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<ForumPostListVo> records = new ArrayList<>();
        for (CoForumPost row : page.getRecords()) {
            records.add(toListVo(row, catNames, users, me));
        }
        out.setRecords(records);
        return out;
    }

    @Transactional(rollbackFor = Exception.class)
    public ForumPostDetailVo detail(String id, String authorization) {
        settingService.assertEnabled();
        CoForumPost post = postService.getById(id);
        if (post == null) {
            throw new JeecgBootException("帖子不存在");
        }
        FdUser me = optionalUser(authorization);
        if (!visible(post.getStatus(), post.getUserId(), me)) {
            throw new JeecgBootException("帖子不存在");
        }
        postMapper.incView(id);
        post = postService.getById(id);
        List<CoForumReply> replies = replyService.lambdaQuery()
                .eq(CoForumReply::getPostId, id)
                .and(w -> {
                    w.eq(CoForumReply::getStatus, CoForumReply.STATUS_PUBLIC);
                    if (me != null) {
                        w.or(inner -> inner.eq(CoForumReply::getUserId, me.getId())
                                .in(CoForumReply::getStatus, CoForumReply.STATUS_REJECTED, CoForumReply.STATUS_PENDING));
                    }
                })
                .orderByAsc(CoForumReply::getCreateTime)
                .list();
        Set<Long> ids = new HashSet<>();
        if (post.getUserId() != null) {
            ids.add(post.getUserId());
        }
        for (CoForumReply reply : replies) {
            if (reply.getUserId() != null) {
                ids.add(reply.getUserId());
            }
        }
        Map<Long, FdUser> users = loadUsersByIds(ids);
        ForumPostDetailVo vo = new ForumPostDetailVo();
        vo.setId(post.getId());
        vo.setCategoryId(post.getCategoryId());
        CoForumCategory cat = categoryService.getById(post.getCategoryId());
        vo.setCategoryName(cat == null ? "" : cat.getName());
        vo.setUserId(post.getUserId());
        FdUser author = users.get(post.getUserId());
        vo.setNickname(displayName(author));
        vo.setAvatar(author == null ? "" : StringUtils.defaultString(author.getAvatar()));
        vo.setMember(isActiveMember(author));
        vo.setTitle(post.getTitle());
        vo.setContent(post.getContent());
        vo.setImages(splitImages(post.getImages()));
        vo.setPinned(post.getPinned() != null && post.getPinned() == 1);
        vo.setFeatured(post.getFeatured() != null && post.getFeatured() == 1);
        boolean rejected = post.getStatus() != null && post.getStatus() == CoForumPost.STATUS_REJECTED;
        boolean pending = post.getStatus() != null && post.getStatus() == CoForumPost.STATUS_PENDING;
        vo.setRejected(rejected);
        vo.setPending(pending);
        if (me != null && post.getUserId() != null && post.getUserId().equals(me.getId())) {
            if (rejected) {
                vo.setRejectHint(guardService.hintForExisting(me.getId(), post.getRejectReason()));
            } else if (pending) {
                vo.setRejectHint(ContentAuditMessage.HINT_PENDING);
            }
        }
        vo.setViewCount(nvl(post.getViewCount()));
        vo.setLikeCount(nvl(post.getLikeCount()));
        vo.setReplyCount(nvl(post.getReplyCount()));
        vo.setFavoriteCount(nvl(post.getFavoriteCount()));
        vo.setCreateTime(post.getCreateTime());
        vo.setPostPoints(0);
        if (me != null) {
            vo.setLiked(liked(me.getId(), CoForumLike.TYPE_POST, post.getId()));
            vo.setFavored(favored(me.getId(), post.getId()));
            vo.setMine(post.getUserId() != null && post.getUserId().equals(me.getId()));
        }
        List<ForumReplyVo> replyVos = new ArrayList<>();
        for (CoForumReply reply : replies) {
            replyVos.add(toReplyVo(reply, users, me, post.getUserId()));
        }
        vo.setReplies(replyVos);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public ForumPostDetailVo createPost(String authorization, ForumPostCreateDTO dto) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        if (!guardService.isEnabled(user.getId())) {
            throw new JeecgBootException(guardService.disabledMessage());
        }
        if (dto == null || StringUtils.isBlank(dto.getCategoryId()) || StringUtils.isBlank(dto.getContent())) {
            throw new JeecgBootException("请填写内容和话题");
        }
        CoForumCategory cat = categoryService.getById(dto.getCategoryId());
        if (cat == null) {
            throw new JeecgBootException("分类不存在");
        }
        String content = dto.getContent().trim();
        String title = StringUtils.trimToEmpty(dto.getTitle());
        if (title.length() == 0) {
            title = content.replace('\n', ' ').replace('\r', ' ').trim();
            if (title.length() > 30) {
                title = title.substring(0, 30);
            }
        }
        if (title.length() > MAX_TITLE) {
            throw new JeecgBootException("标题最多 " + MAX_TITLE + " 字");
        }
        if (content.length() > MAX_POST) {
            throw new JeecgBootException("正文最多 " + MAX_POST + " 字");
        }
        String images = joinImages(dto.getImages());
        Date now = new Date();
        CoForumPost post = new CoForumPost();
        post.setId(ForumIds.snowflake());
        post.setCreateTime(now);
        post.setUpdateTime(now);
        post.setCategoryId(dto.getCategoryId());
        post.setUserId(user.getId());
        post.setTitle(title);
        post.setContent(content);
        post.setImages(images);
        post.setStatus(CoForumPost.STATUS_PENDING);
        post.setPinned(0);
        post.setFeatured(0);
        post.setViewCount(0);
        post.setLikeCount(0);
        post.setReplyCount(0);
        post.setLastReplyTime(now);
        postService.save(post);
        log.info("广场发帖 id={} user={} status=pending", post.getId(), user.getId());
        enqueueAudit(ContentAuditMessage.FORUM_POST, post.getId());
        return toCreatedVo(post, user, cat.getName(), 0, ContentAuditMessage.HINT_PENDING);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteOwnPost(String authorization, String id) {
        FdUser user = userService.requireActiveUser(authorization);
        CoForumPost post = postService.getById(id);
        if (post == null) {
            throw new JeecgBootException("帖子不存在");
        }
        if (post.getUserId() == null || !post.getUserId().equals(user.getId())) {
            throw new JeecgBootException("只能删除自己的帖子");
        }
        List<CoForumReply> replies = replyService.lambdaQuery()
                .eq(CoForumReply::getPostId, id)
                .list();
        List<String> replyIds = new ArrayList<>();
        for (CoForumReply reply : replies) {
            replyIds.add(reply.getId());
        }
        likeService.remove(new LambdaQueryWrapper<CoForumLike>()
                .eq(CoForumLike::getTargetType, CoForumLike.TYPE_POST)
                .eq(CoForumLike::getTargetId, id));
        if (!replyIds.isEmpty()) {
            likeService.remove(new LambdaQueryWrapper<CoForumLike>()
                    .eq(CoForumLike::getTargetType, CoForumLike.TYPE_REPLY)
                    .in(CoForumLike::getTargetId, replyIds));
        }
        replyService.remove(new LambdaQueryWrapper<CoForumReply>()
                .eq(CoForumReply::getPostId, id));
        postService.removeById(id);
        log.info("广场删帖 id={} user={}", id, user.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public ForumReplyVo createReply(String authorization, ForumReplyCreateDTO dto) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        if (!guardService.isEnabled(user.getId())) {
            throw new JeecgBootException(guardService.disabledMessage());
        }
        if (dto == null || StringUtils.isBlank(dto.getPostId()) || StringUtils.isBlank(dto.getContent())) {
            throw new JeecgBootException("请填写回复内容");
        }
        CoForumPost post = postService.getById(dto.getPostId());
        if (post == null || post.getStatus() == null || post.getStatus() != CoForumPost.STATUS_PUBLIC) {
            throw new JeecgBootException("帖子不存在或未通过审核");
        }
        String content = dto.getContent().trim();
        if (content.length() > MAX_REPLY) {
            throw new JeecgBootException("回复最多 " + MAX_REPLY + " 字");
        }
        CoForumReply parent = null;
        if (StringUtils.isNotBlank(dto.getParentId())) {
            parent = replyService.getById(dto.getParentId());
            if (parent == null || !dto.getPostId().equals(parent.getPostId())) {
                throw new JeecgBootException("回复的评论不存在");
            }
            if (parent.getStatus() == null || parent.getStatus() != CoForumReply.STATUS_PUBLIC) {
                throw new JeecgBootException("该评论审核中或未通过，无法回复");
            }
        }
        Date now = new Date();
        CoForumReply reply = new CoForumReply();
        reply.setId(ForumIds.snowflake());
        reply.setCreateTime(now);
        reply.setUpdateTime(now);
        reply.setPostId(dto.getPostId());
        reply.setUserId(user.getId());
        reply.setContent(content);
        reply.setStatus(CoForumReply.STATUS_PENDING);
        reply.setLikeCount(0);
        reply.setFeatured(0);
        if (parent != null) {
            reply.setParentId(parent.getId());
            reply.setReplyToUserId(parent.getUserId());
            FdUser parentUser = userService.getById(parent.getUserId());
            reply.setReplyToNickname(displayName(parentUser));
        }
        replyService.save(reply);
        log.info("广场回帖 id={} post={} user={} status=pending", reply.getId(), dto.getPostId(), user.getId());
        enqueueAudit(ContentAuditMessage.FORUM_REPLY, reply.getId());
        ForumReplyVo vo = toReplyVo(reply, loadUsersByIds(Set.of(user.getId())), user, post.getUserId());
        vo.setRejectHint(ContentAuditMessage.HINT_PENDING);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public ForumToggleVo toggleLike(String authorization, String targetType, String targetId) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        String type = CoForumLike.TYPE_REPLY.equals(targetType) ? CoForumLike.TYPE_REPLY : CoForumLike.TYPE_POST;
        CoForumLike existing = likeService.lambdaQuery()
                .eq(CoForumLike::getUserId, user.getId())
                .eq(CoForumLike::getTargetType, type)
                .eq(CoForumLike::getTargetId, targetId)
                .one();
        boolean on;
        if (existing == null) {
            CoForumLike row = new CoForumLike();
            row.setId(ForumIds.snowflake());
            row.setCreateTime(new Date());
            row.setUserId(user.getId());
            row.setTargetType(type);
            row.setTargetId(targetId);
            likeService.save(row);
            bumpLike(type, targetId, 1);
            on = true;
        } else {
            likeService.removeById(existing.getId());
            bumpLike(type, targetId, -1);
            on = false;
        }
        ForumToggleVo vo = new ForumToggleVo();
        vo.setOn(on);
        vo.setCount(likeCount(type, targetId));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public ForumToggleVo toggleFavorite(String authorization, String id) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        CoForumPost post = postService.getById(id);
        if (post == null || !visible(post.getStatus(), post.getUserId(), user)) {
            throw new JeecgBootException("帖子不存在");
        }
        CoForumFavorite existing = favoriteService.lambdaQuery()
                .eq(CoForumFavorite::getPostId, id)
                .eq(CoForumFavorite::getUserId, user.getId())
                .one();
        boolean on;
        if (existing == null) {
            CoForumFavorite row = new CoForumFavorite();
            row.setId(ForumIds.snowflake());
            row.setCreateTime(new Date());
            row.setPostId(id);
            row.setUserId(user.getId());
            row.setTitle(post.getTitle());
            favoriteService.save(row);
            postMapper.addFavorite(id, 1);
            on = true;
        } else {
            favoriteService.removeById(existing.getId());
            postMapper.addFavorite(id, -1);
            on = false;
        }
        post = postService.getById(id);
        ForumToggleVo vo = new ForumToggleVo();
        vo.setOn(on);
        vo.setCount(nvl(post == null ? null : post.getFavoriteCount()));
        log.info("广场收藏 post={} user={} on={}", id, user.getId(), on);
        return vo;
    }

    public List<ForumPostListVo> listFavorites(String authorization) {
        settingService.assertEnabled();
        FdUser me = userService.requireActiveUser(authorization);
        List<CoForumFavorite> rows = favoriteService.lambdaQuery()
                .eq(CoForumFavorite::getUserId, me.getId())
                .orderByDesc(CoForumFavorite::getCreateTime)
                .list();
        List<ForumPostListVo> list = new ArrayList<>();
        if (rows.isEmpty()) {
            return list;
        }
        List<String> ids = new ArrayList<>();
        for (CoForumFavorite row : rows) {
            if (StringUtils.isNotBlank(row.getPostId())) {
                ids.add(row.getPostId());
            }
        }
        if (ids.isEmpty()) {
            return list;
        }
        List<CoForumPost> posts = postService.listByIds(ids);
        Map<String, CoForumPost> postMap = new HashMap<>();
        for (CoForumPost post : posts) {
            postMap.put(post.getId(), post);
        }
        Map<String, String> catNames = categoryNames();
        Map<Long, FdUser> users = loadUsers(posts);
        for (CoForumFavorite row : rows) {
            CoForumPost post = postMap.get(row.getPostId());
            if (post == null || !visible(post.getStatus(), post.getUserId(), me)) {
                continue;
            }
            ForumPostListVo vo = toListVo(post, catNames, users, me);
            vo.setFavored(true);
            list.add(vo);
        }
        log.info("广场收藏列表 user={} size={}", me.getId(), list.size());
        return list;
    }

    public void auditPost(String id) {
        CoForumPost post = postService.getById(id);
        if (post == null || post.getStatus() == null || post.getStatus() != CoForumPost.STATUS_PENDING) {
            return;
        }
        String text = StringUtils.defaultString(post.getTitle()) + "\n" + StringUtils.defaultString(post.getContent());
        ModerationResult moderate = moderationService.moderate(text);
        if (moderate.isReject()) {
            String reason = StringUtils.defaultIfBlank(moderate.getReason(), "内容不符合社区规范");
            post.setStatus(CoForumPost.STATUS_REJECTED);
            post.setRejectReason(reason);
            post.setUpdateTime(new Date());
            postService.updateById(post);
            if (post.getUserId() != null) {
                guardService.onRejected(post.getUserId(), reason);
            }
            log.info("广场发帖审核拒绝 id={}", id);
            return;
        }
        post.setStatus(CoForumPost.STATUS_PUBLIC);
        post.setRejectReason(null);
        post.setUpdateTime(new Date());
        postService.updateById(post);
        if (post.getUserId() != null) {
            awardPost(post.getUserId(), post.getId());
        }
        log.info("广场发帖审核通过 id={}", id);
    }

    public void auditReply(String id) {
        CoForumReply reply = replyService.getById(id);
        if (reply == null || reply.getStatus() == null || reply.getStatus() != CoForumReply.STATUS_PENDING) {
            return;
        }
        ModerationResult moderate = moderationService.moderate(StringUtils.defaultString(reply.getContent()));
        if (moderate.isReject()) {
            String reason = StringUtils.defaultIfBlank(moderate.getReason(), "内容不符合社区规范");
            reply.setStatus(CoForumReply.STATUS_REJECTED);
            reply.setRejectReason(reason);
            reply.setUpdateTime(new Date());
            replyService.updateById(reply);
            if (reply.getUserId() != null) {
                guardService.onRejected(reply.getUserId(), reason);
            }
            log.info("广场回帖审核拒绝 id={}", id);
            return;
        }
        reply.setStatus(CoForumReply.STATUS_PUBLIC);
        reply.setRejectReason(null);
        reply.setUpdateTime(new Date());
        replyService.updateById(reply);
        if (StringUtils.isNotBlank(reply.getPostId())) {
            postMapper.addReply(reply.getPostId(), 1);
        }
        log.info("广场回帖审核通过 id={}", id);
    }

    private void enqueueAudit(String biz, String id) {
        Runnable task = () -> {
            try {
                contentAuditPublisher.submit(biz, id);
            } catch (Exception e) {
                log.warn("内容审核入队失败，改为同步 biz={} id={}", biz, id, e);
                if (ContentAuditMessage.FORUM_POST.equals(biz)) {
                    auditPost(id);
                } else if (ContentAuditMessage.FORUM_REPLY.equals(biz)) {
                    auditReply(id);
                }
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    private void bumpLike(String type, String targetId, int delta) {
        if (CoForumLike.TYPE_REPLY.equals(type)) {
            replyMapper.addLike(targetId, delta);
        } else {
            postMapper.addLike(targetId, delta);
        }
    }

    private int likeCount(String type, String targetId) {
        if (CoForumLike.TYPE_REPLY.equals(type)) {
            CoForumReply reply = replyService.getById(targetId);
            return nvl(reply == null ? null : reply.getLikeCount());
        }
        CoForumPost post = postService.getById(targetId);
        return nvl(post == null ? null : post.getLikeCount());
    }

    private int awardPost(Long userId, String postId) {
        ForumSettingVo rules = settingService.getRules();
        if (rules.getPostPoints() <= 0) {
            return 0;
        }
        PointsFacade facade = pointsFacade.getIfAvailable();
        if (facade == null) {
            return 0;
        }
        boolean ok = facade.addOnce(userId, rules.getPostPoints(), "forum_post", postId, "广场发帖");
        return ok ? rules.getPostPoints() : 0;
    }

    private boolean visible(Integer status, Long authorId, FdUser me) {
        if (status != null && status == CoForumPost.STATUS_PUBLIC) {
            return true;
        }
        return me != null && authorId != null && authorId.equals(me.getId());
    }

    private boolean liked(Long userId, String type, String targetId) {
        return likeService.lambdaQuery()
                .eq(CoForumLike::getUserId, userId)
                .eq(CoForumLike::getTargetType, type)
                .eq(CoForumLike::getTargetId, targetId)
                .count() > 0;
    }

    private boolean favored(Long userId, String postId) {
        return favoriteService.lambdaQuery()
                .eq(CoForumFavorite::getUserId, userId)
                .eq(CoForumFavorite::getPostId, postId)
                .count() > 0;
    }

    private ForumPostDetailVo toCreatedVo(CoForumPost post, FdUser user, String categoryName,
                                          int awarded, String hint) {
        ForumPostDetailVo vo = new ForumPostDetailVo();
        vo.setId(post.getId());
        vo.setCategoryId(post.getCategoryId());
        vo.setCategoryName(StringUtils.defaultString(categoryName));
        vo.setUserId(user.getId());
        vo.setNickname(displayName(user));
        vo.setAvatar(StringUtils.defaultString(user.getAvatar()));
        vo.setMember(isActiveMember(user));
        vo.setTitle(post.getTitle());
        vo.setContent(post.getContent());
        vo.setImages(splitImages(post.getImages()));
        vo.setPinned(false);
        vo.setFeatured(false);
        boolean rejected = post.getStatus() != null && post.getStatus() == CoForumPost.STATUS_REJECTED;
        boolean pending = post.getStatus() != null && post.getStatus() == CoForumPost.STATUS_PENDING;
        vo.setRejected(rejected);
        vo.setPending(pending);
        vo.setRejectHint(hint);
        vo.setLiked(false);
        vo.setFavored(false);
        vo.setMine(true);
        vo.setViewCount(0);
        vo.setLikeCount(0);
        vo.setReplyCount(0);
        vo.setFavoriteCount(0);
        vo.setPostPoints(awarded);
        vo.setCreateTime(post.getCreateTime());
        vo.setReplies(new ArrayList<>());
        return vo;
    }

    private ForumPostListVo toListVo(CoForumPost row, Map<String, String> catNames, Map<Long, FdUser> users, FdUser me) {
        ForumPostListVo vo = new ForumPostListVo();
        vo.setId(row.getId());
        vo.setCategoryId(row.getCategoryId());
        vo.setCategoryName(catNames.getOrDefault(row.getCategoryId(), ""));
        vo.setUserId(row.getUserId());
        FdUser author = users.get(row.getUserId());
        vo.setNickname(displayName(author));
        vo.setAvatar(author == null ? "" : StringUtils.defaultString(author.getAvatar()));
        vo.setMember(isActiveMember(author));
        vo.setTitle(row.getTitle());
        String body = StringUtils.defaultString(row.getContent());
        vo.setSummary(body.length() > 80 ? body.substring(0, 80) + "…" : body);
        List<String> images = splitImages(row.getImages());
        vo.setImages(images);
        vo.setCoverUrl(images.isEmpty() ? "" : images.get(0));
        vo.setPinned(row.getPinned() != null && row.getPinned() == 1);
        vo.setFeatured(row.getFeatured() != null && row.getFeatured() == 1);
        boolean rejected = row.getStatus() != null && row.getStatus() == CoForumPost.STATUS_REJECTED;
        boolean pending = row.getStatus() != null && row.getStatus() == CoForumPost.STATUS_PENDING;
        vo.setRejected(rejected);
        vo.setPending(pending);
        if (me != null && row.getUserId() != null && row.getUserId().equals(me.getId())) {
            if (rejected) {
                vo.setRejectHint(guardService.hintForExisting(me.getId(), row.getRejectReason()));
            } else if (pending) {
                vo.setRejectHint(ContentAuditMessage.HINT_PENDING);
            }
        }
        vo.setViewCount(nvl(row.getViewCount()));
        vo.setLikeCount(nvl(row.getLikeCount()));
        vo.setReplyCount(nvl(row.getReplyCount()));
        vo.setFavoriteCount(nvl(row.getFavoriteCount()));
        vo.setCreateTime(row.getCreateTime());
        if (me != null) {
            vo.setLiked(liked(me.getId(), CoForumLike.TYPE_POST, row.getId()));
            vo.setFavored(favored(me.getId(), row.getId()));
            vo.setMine(row.getUserId() != null && row.getUserId().equals(me.getId()));
        }
        return vo;
    }

    private ForumReplyVo toReplyVo(CoForumReply reply, Map<Long, FdUser> users, FdUser me, Long postAuthorId) {
        ForumReplyVo vo = new ForumReplyVo();
        vo.setId(reply.getId());
        vo.setPostId(reply.getPostId());
        vo.setUserId(reply.getUserId());
        FdUser author = users.get(reply.getUserId());
        vo.setNickname(displayName(author));
        vo.setAvatar(author == null ? "" : StringUtils.defaultString(author.getAvatar()));
        vo.setParentId(reply.getParentId());
        vo.setReplyToNickname(reply.getReplyToNickname());
        vo.setContent(reply.getContent());
        boolean rejected = reply.getStatus() != null && reply.getStatus() == CoForumReply.STATUS_REJECTED;
        boolean pending = reply.getStatus() != null && reply.getStatus() == CoForumReply.STATUS_PENDING;
        vo.setRejected(rejected);
        vo.setPending(pending);
        vo.setFeatured(reply.getFeatured() != null && reply.getFeatured() == 1);
        vo.setAuthor(postAuthorId != null && reply.getUserId() != null && postAuthorId.equals(reply.getUserId()));
        if (me != null && reply.getUserId() != null && reply.getUserId().equals(me.getId())) {
            if (rejected) {
                vo.setRejectHint(guardService.hintForExisting(me.getId(), reply.getRejectReason()));
            } else if (pending) {
                vo.setRejectHint(ContentAuditMessage.HINT_PENDING);
            }
        }
        vo.setLikeCount(nvl(reply.getLikeCount()));
        vo.setCreateTime(reply.getCreateTime());
        if (me != null) {
            vo.setLiked(liked(me.getId(), CoForumLike.TYPE_REPLY, reply.getId()));
        }
        return vo;
    }

    private Map<String, String> categoryNames() {
        Map<String, String> map = new HashMap<>();
        for (CoForumCategory cat : categoryService.list()) {
            map.put(cat.getId(), cat.getName());
        }
        return map;
    }

    private Map<Long, FdUser> loadUsers(List<CoForumPost> rows) {
        Set<Long> ids = new HashSet<>();
        for (CoForumPost row : rows) {
            if (row.getUserId() != null) {
                ids.add(row.getUserId());
            }
        }
        return loadUsersByIds(ids);
    }

    private Map<Long, FdUser> loadUsersByIds(Set<Long> ids) {
        Map<Long, FdUser> map = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            return map;
        }
        List<FdUser> users = userService.listByIds(ids);
        for (FdUser user : users) {
            map.put(user.getId(), user);
        }
        return map;
    }

    private FdUser optionalUser(String authorization) {
        if (StringUtils.isBlank(authorization)) {
            return null;
        }
        try {
            return userService.requireActiveUser(authorization);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isActiveMember(FdUser user) {
        if (user == null || user.getMemberStatus() == null || user.getMemberStatus() != 1) {
            return false;
        }
        Long expire = user.getMemberExpireTime();
        if (expire == null || expire <= 0) {
            return true;
        }
        return expire > System.currentTimeMillis();
    }

    private String displayName(FdUser user) {
        if (user == null) {
            return "用户";
        }
        return StringUtils.defaultIfBlank(user.getNickname(), StringUtils.defaultIfBlank(user.getUsername(), "用户"));
    }

    private static String joinImages(List<String> images) {
        if (images == null || images.isEmpty()) {
            return "";
        }
        List<String> ok = new ArrayList<>();
        for (String raw : images) {
            if (StringUtils.isBlank(raw)) {
                continue;
            }
            String url = raw.trim();
            if (url.length() > 512) {
                continue;
            }
            boolean allowed = url.startsWith("http://") || url.startsWith("https://")
                    || url.contains("/user/common/static/") || url.contains("/sys/common/static/")
                    || url.startsWith("forum/");
            if (!allowed) {
                continue;
            }
            ok.add(url);
            if (ok.size() >= 9) {
                break;
            }
        }
        return String.join(",", ok);
    }

    private static List<String> splitImages(String raw) {
        List<String> list = new ArrayList<>();
        if (StringUtils.isBlank(raw)) {
            return list;
        }
        String[] parts = raw.split(",");
        for (String part : parts) {
            if (StringUtils.isNotBlank(part)) {
                list.add(part.trim());
            }
        }
        return list;
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
