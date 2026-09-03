package org.jeecg.modules.blog.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.base.moderation.AliyunContentModerationService;
import org.jeecg.modules.base.moderation.ContentAuditMessage;
import org.jeecg.modules.base.moderation.ContentAuditPublisher;
import org.jeecg.modules.base.moderation.ModerationResult;
import org.jeecg.modules.blog.dto.BlogCommentPostDTO;
import org.jeecg.modules.blog.dto.BlogCommentVoteDTO;
import org.jeecg.modules.blog.entity.CoBlogArticle;
import org.jeecg.modules.blog.entity.CoBlogComment;
import org.jeecg.modules.blog.entity.CoBlogCommentVote;
import org.jeecg.modules.blog.mapper.CoBlogArticleMapper;
import org.jeecg.modules.blog.mapper.CoBlogCommentVoteMapper;
import org.jeecg.modules.blog.util.BlogIds;
import org.jeecg.modules.blog.vo.BlogCommentVo;
import org.jeecg.modules.blog.vo.BlogCommentVoteRow;
import org.jeecg.modules.blog.vo.BlogCommentVoteVo;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlogCommentAppService {

    public static final int MAX_CONTENT_LEN = 500;

    private final BlogSettingService settingService;
    private final BlogCommentUserGuardService guardService;
    private final CoBlogArticleService articleService;
    private final CoBlogArticleMapper articleMapper;
    private final CoBlogCommentService commentService;
    private final CoBlogCommentVoteMapper voteMapper;
    private final AliyunContentModerationService moderationService;
    private final ContentAuditPublisher contentAuditPublisher;
    private final IFdUserService userService;

    public List<BlogCommentVo> list(String articleId, String authorization) {
        settingService.assertEnabled();
        if (StringUtils.isBlank(articleId)) {
            return List.of();
        }
        FdUser me = optionalUser(authorization);
        LambdaQueryWrapper<CoBlogComment> qw = new LambdaQueryWrapper<CoBlogComment>()
                .eq(CoBlogComment::getArticleId, articleId)
                .and(w -> {
                    w.eq(CoBlogComment::getStatus, CoBlogComment.STATUS_PUBLIC);
                    if (me != null) {
                        w.or(inner -> inner.eq(CoBlogComment::getUserId, me.getId())
                                .in(CoBlogComment::getStatus, CoBlogComment.STATUS_REJECTED, CoBlogComment.STATUS_PENDING));
                    }
                })
                .orderByAsc(CoBlogComment::getCreateTime);
        List<CoBlogComment> rows = commentService.list(qw);
        Map<Long, FdUser> users = loadUsers(rows);
        List<BlogCommentVo> tree = toTree(rows, users, me);
        fillRejectHints(tree, me);
        fillVotes(tree, articleId, me);
        log.info("专栏评论列表 article={} user={} rows={} roots={}", articleId, me == null ? "guest" : me.getId(), rows.size(), tree.size());
        return tree;
    }

    @Transactional(rollbackFor = Exception.class)
    public BlogCommentVo post(String articleId, String authorization, BlogCommentPostDTO dto) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        if (!guardService.isEnabled(user.getId())) {
            throw new JeecgBootException(guardService.disabledMessage());
        }
        CoBlogArticle article = articleService.getById(articleId);
        if (article == null || article.getStatus() == null || article.getStatus() != 1) {
            throw new JeecgBootException("文章不存在");
        }
        if (dto == null || StringUtils.isBlank(dto.getContent())) {
            throw new JeecgBootException("请填写评论内容");
        }
        String content = dto.getContent().trim();
        if (content.length() > MAX_CONTENT_LEN) {
            throw new JeecgBootException("评论最多 " + MAX_CONTENT_LEN + " 字");
        }
        CoBlogComment parent = null;
        if (StringUtils.isNotBlank(dto.getParentId())) {
            parent = commentService.getById(dto.getParentId());
            if (parent == null || !articleId.equals(parent.getArticleId())) {
                throw new JeecgBootException("回复的评论不存在");
            }
            if (parent.getStatus() == null || parent.getStatus() != CoBlogComment.STATUS_PUBLIC) {
                throw new JeecgBootException("该评论审核中或未通过，无法回复");
            }
        }
        Date now = new Date();
        CoBlogComment row = new CoBlogComment();
        row.setId(BlogIds.snowflake());
        row.setCreateTime(now);
        row.setUpdateTime(now);
        row.setArticleId(articleId);
        row.setUserId(user.getId());
        row.setContent(content);
        row.setStatus(CoBlogComment.STATUS_PENDING);
        row.setLikeCount(0);
        row.setDislikeCount(0);
        if (parent != null) {
            row.setParentId(parent.getId());
            row.setRootId(StringUtils.defaultIfBlank(parent.getRootId(), parent.getId()));
            row.setReplyToUserId(parent.getUserId());
            FdUser parentUser = userService.getById(parent.getUserId());
            row.setReplyToNickname(displayName(parentUser));
        }
        commentService.save(row);
        if (parent == null) {
            row.setRootId(row.getId());
            commentService.updateById(row);
        }
        log.info("专栏评论 id={} article={} user={} status=pending", row.getId(), articleId, user.getId());
        enqueueAudit(row.getId());
        Map<Long, FdUser> users = new HashMap<>();
        users.put(user.getId(), user);
        BlogCommentVo vo = toVo(row, users, user);
        vo.setMine(true);
        vo.setHint(ContentAuditMessage.HINT_PENDING);
        vo.setLikeCount(0);
        vo.setDislikeCount(0);
        vo.setMyVote(0);
        vo.setReplyCount(0);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public BlogCommentVoteVo vote(String authorization, BlogCommentVoteDTO dto) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        if (dto == null || StringUtils.isBlank(dto.getCommentId())) {
            throw new JeecgBootException("请先登录");
        }
        int action = dto.getVote() == null ? 0 : dto.getVote();
        if (action != CoBlogCommentVote.LIKE && action != CoBlogCommentVote.DISLIKE) {
            throw new JeecgBootException("无效的点赞操作");
        }
        CoBlogComment comment = commentService.getById(dto.getCommentId());
        if (comment == null) {
            throw new JeecgBootException("评论不存在");
        }
        CoBlogCommentVote existing = voteMapper.selectOne(new LambdaQueryWrapper<CoBlogCommentVote>()
                .eq(CoBlogCommentVote::getUserId, user.getId())
                .eq(CoBlogCommentVote::getCommentId, dto.getCommentId())
                .last("LIMIT 1"));
        int myVote = 0;
        Date now = new Date();
        if (existing == null) {
            CoBlogCommentVote row = new CoBlogCommentVote();
            row.setId(BlogIds.snowflake());
            row.setCommentId(dto.getCommentId());
            row.setUserId(user.getId());
            row.setVote(action);
            row.setCreateTime(now);
            voteMapper.insert(row);
            bumpCount(dto.getCommentId(), action, 1);
            myVote = action;
        } else if (existing.getVote() != null && existing.getVote() == action) {
            voteMapper.deleteById(existing.getId());
            bumpCount(dto.getCommentId(), action, -1);
            myVote = 0;
        } else {
            int old = existing.getVote() == null ? 0 : existing.getVote();
            existing.setVote(action);
            voteMapper.updateById(existing);
            if (old != 0) {
                bumpCount(dto.getCommentId(), old, -1);
            }
            bumpCount(dto.getCommentId(), action, 1);
            myVote = action;
        }
        CoBlogComment fresh = commentService.getById(dto.getCommentId());
        BlogCommentVoteVo result = new BlogCommentVoteVo();
        result.setCommentId(dto.getCommentId());
        result.setLikeCount(nvl(fresh == null ? null : fresh.getLikeCount()));
        result.setDislikeCount(nvl(fresh == null ? null : fresh.getDislikeCount()));
        result.setMyVote(myVote);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteOwn(String authorization, String id) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        if (StringUtils.isBlank(id)) {
            throw new JeecgBootException("评论不存在");
        }
        CoBlogComment row = commentService.getById(id);
        if (row == null) {
            throw new JeecgBootException("评论不存在");
        }
        if (row.getUserId() == null || !row.getUserId().equals(user.getId())) {
            throw new JeecgBootException("只能删除自己的评论");
        }
        deleteWithReplies(id);
        log.info("专栏评论自删 id={} user={} article={}", id, user.getId(), row.getArticleId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteWithReplies(String id) {
        if (StringUtils.isBlank(id)) {
            return;
        }
        CoBlogComment row = commentService.getById(id);
        if (row == null) {
            return;
        }
        List<CoBlogComment> related;
        if (StringUtils.isBlank(row.getParentId()) || id.equals(row.getRootId())) {
            related = commentService.list(new LambdaQueryWrapper<CoBlogComment>()
                    .eq(CoBlogComment::getId, id)
                    .or()
                    .eq(CoBlogComment::getRootId, id));
        } else {
            String rootId = StringUtils.defaultIfBlank(row.getRootId(), row.getId());
            List<CoBlogComment> thread = commentService.list(new LambdaQueryWrapper<CoBlogComment>()
                    .eq(CoBlogComment::getId, rootId)
                    .or()
                    .eq(CoBlogComment::getRootId, rootId));
            related = collectSelfAndDescendants(thread, id);
            if (related.isEmpty()) {
                related = List.of(row);
            }
        }
        List<String> ids = new ArrayList<>();
        int publicCount = 0;
        for (CoBlogComment item : related) {
            ids.add(item.getId());
            if (item.getStatus() != null && item.getStatus() == CoBlogComment.STATUS_PUBLIC) {
                publicCount++;
            }
        }
        if (!ids.isEmpty()) {
            voteMapper.delete(new LambdaQueryWrapper<CoBlogCommentVote>()
                    .in(CoBlogCommentVote::getCommentId, ids));
        }
        commentService.removeByIds(ids);
        if (publicCount > 0 && StringUtils.isNotBlank(row.getArticleId())) {
            articleMapper.addComment(row.getArticleId(), -publicCount);
        }
    }

    public void auditComment(String id) {
        CoBlogComment row = commentService.getById(id);
        if (row == null || row.getStatus() == null || row.getStatus() != CoBlogComment.STATUS_PENDING) {
            return;
        }
        ModerationResult moderate = moderationService.moderate(StringUtils.defaultString(row.getContent()));
        if (moderate.isReject()) {
            String reason = readableRejectReason(moderate);
            row.setStatus(CoBlogComment.STATUS_REJECTED);
            row.setRejectReason(reason);
            row.setUpdateTime(new Date());
            commentService.updateById(row);
            if (row.getUserId() != null) {
                guardService.onRejected(row.getUserId(), reason);
            }
            log.info("专栏评论审核拒绝 id={}", id);
            return;
        }
        row.setStatus(CoBlogComment.STATUS_PUBLIC);
        row.setRejectReason(null);
        row.setUpdateTime(new Date());
        commentService.updateById(row);
        if (StringUtils.isNotBlank(row.getArticleId())) {
            articleMapper.addComment(row.getArticleId(), 1);
        }
        log.info("专栏评论审核通过 id={}", id);
    }

    private void enqueueAudit(String id) {
        Runnable task = () -> {
            try {
                contentAuditPublisher.submit(ContentAuditMessage.BLOG_COMMENT, id);
            } catch (Exception e) {
                log.warn("专栏评论审核入队失败，改为同步 id={}", id, e);
                auditComment(id);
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

    private void bumpCount(String commentId, int vote, int delta) {
        if (vote == CoBlogCommentVote.LIKE) {
            voteMapper.addLike(commentId, delta);
        } else if (vote == CoBlogCommentVote.DISLIKE) {
            voteMapper.addDislike(commentId, delta);
        }
    }

    private List<BlogCommentVo> toTree(List<CoBlogComment> rows, Map<Long, FdUser> users, FdUser me) {
        Map<String, BlogCommentVo> byId = new HashMap<>();
        List<BlogCommentVo> roots = new ArrayList<>();
        for (CoBlogComment row : rows) {
            byId.put(row.getId(), toVo(row, users, me));
        }
        for (CoBlogComment row : rows) {
            BlogCommentVo vo = byId.get(row.getId());
            if (StringUtils.isBlank(row.getParentId())) {
                roots.add(vo);
                continue;
            }
            BlogCommentVo parent = byId.get(row.getParentId());
            if (parent != null) {
                ensureReplies(parent).add(vo);
                continue;
            }
            BlogCommentVo root = byId.get(StringUtils.defaultIfBlank(row.getRootId(), row.getParentId()));
            if (root != null && !root.getId().equals(vo.getId())) {
                ensureReplies(root).add(vo);
            } else {
                roots.add(vo);
            }
        }
        return roots;
    }

    private static List<BlogCommentVo> ensureReplies(BlogCommentVo vo) {
        if (vo.getReplies() == null) {
            vo.setReplies(new ArrayList<>());
        }
        return vo.getReplies();
    }

    private BlogCommentVo toVo(CoBlogComment row, Map<Long, FdUser> users, FdUser me) {
        BlogCommentVo vo = new BlogCommentVo();
        vo.setId(row.getId());
        vo.setArticleId(row.getArticleId());
        vo.setUserId(row.getUserId());
        vo.setMine(me != null && row.getUserId() != null && row.getUserId().equals(me.getId()));
        FdUser author = users.get(row.getUserId());
        vo.setNickname(displayName(author));
        vo.setAvatar(author == null ? "" : StringUtils.defaultString(author.getAvatar()));
        vo.setParentId(row.getParentId());
        vo.setRootId(row.getRootId());
        vo.setReplyToNickname(row.getReplyToNickname());
        vo.setContent(row.getContent());
        vo.setStatus(row.getStatus());
        vo.setRejectReason(row.getRejectReason());
        vo.setCreateTime(formatTime(row.getCreateTime()));
        vo.setLikeCount(nvl(row.getLikeCount()));
        vo.setDislikeCount(nvl(row.getDislikeCount()));
        vo.setMyVote(0);
        vo.setReplyCount(0);
        return vo;
    }

    private void fillVotes(List<BlogCommentVo> tree, String articleId, FdUser me) {
        Map<String, Integer> mine = new HashMap<>();
        if (me != null && StringUtils.isNotBlank(articleId)) {
            List<BlogCommentVoteRow> rows = voteMapper.findUserVotes(me.getId(), articleId);
            if (rows != null) {
                for (BlogCommentVoteRow row : rows) {
                    if (row.getCommentId() != null) {
                        mine.put(row.getCommentId(), nvl(row.getVote()));
                    }
                }
            }
        }
        applyVotes(tree, mine);
    }

    private void applyVotes(List<BlogCommentVo> nodes, Map<String, Integer> mine) {
        if (nodes == null) {
            return;
        }
        for (BlogCommentVo vo : nodes) {
            vo.setLikeCount(nvl(vo.getLikeCount()));
            vo.setDislikeCount(nvl(vo.getDislikeCount()));
            vo.setMyVote(mine.getOrDefault(vo.getId(), 0));
            applyVotes(vo.getReplies(), mine);
            vo.setReplyCount(countDescendants(vo));
        }
    }

    private static int countDescendants(BlogCommentVo vo) {
        if (vo.getReplies() == null || vo.getReplies().isEmpty()) {
            return 0;
        }
        int n = vo.getReplies().size();
        for (BlogCommentVo child : vo.getReplies()) {
            n += countDescendants(child);
        }
        return n;
    }

    private void fillRejectHints(List<BlogCommentVo> nodes, FdUser me) {
        if (nodes == null || me == null) {
            return;
        }
        for (BlogCommentVo vo : nodes) {
            if (vo.getStatus() != null && me.getId() != null && me.getId().equals(vo.getUserId())) {
                if (vo.getStatus() == CoBlogComment.STATUS_REJECTED) {
                    vo.setHint(guardService.hintForExisting(me.getId(), vo.getRejectReason()));
                } else if (vo.getStatus() == CoBlogComment.STATUS_PENDING) {
                    vo.setHint(ContentAuditMessage.HINT_PENDING);
                }
            }
            fillRejectHints(vo.getReplies(), me);
        }
    }

    private Map<Long, FdUser> loadUsers(List<CoBlogComment> rows) {
        Set<Long> ids = new HashSet<>();
        for (CoBlogComment row : rows) {
            if (row.getUserId() != null) {
                ids.add(row.getUserId());
            }
        }
        Map<Long, FdUser> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        for (FdUser user : userService.listByIds(ids)) {
            map.put(user.getId(), user);
        }
        return map;
    }

    private static List<CoBlogComment> collectSelfAndDescendants(List<CoBlogComment> all, String id) {
        Map<String, List<CoBlogComment>> byParent = new HashMap<>();
        CoBlogComment self = null;
        for (CoBlogComment item : all) {
            if (id.equals(item.getId())) {
                self = item;
            }
            if (StringUtils.isNotBlank(item.getParentId())) {
                byParent.computeIfAbsent(item.getParentId(), k -> new ArrayList<>()).add(item);
            }
        }
        List<CoBlogComment> related = new ArrayList<>();
        if (self != null) {
            related.add(self);
        }
        Deque<String> stack = new ArrayDeque<>();
        stack.push(id);
        while (!stack.isEmpty()) {
            List<CoBlogComment> kids = byParent.get(stack.pop());
            if (kids == null) {
                continue;
            }
            for (CoBlogComment kid : kids) {
                related.add(kid);
                stack.push(kid.getId());
            }
        }
        return related;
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

    private String displayName(FdUser user) {
        if (user == null) {
            return "用户";
        }
        return StringUtils.defaultIfBlank(user.getNickname(), StringUtils.defaultIfBlank(user.getUsername(), "用户"));
    }

    private static String readableRejectReason(ModerationResult moderate) {
        String raw = moderate == null ? null : moderate.getReason();
        if (StringUtils.isBlank(raw)) {
            return "内容不符合社区规范";
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("{")) {
            try {
                JSONObject obj = JSON.parseObject(trimmed);
                String tips = StringUtils.defaultIfBlank(obj.getString("riskTips"), obj.getString("riskWords"));
                if (StringUtils.isNotBlank(tips)) {
                    return "内容包含违规信息（" + tips + "）";
                }
            } catch (Exception ignored) {
            }
        }
        return trimmed;
    }

    private static String formatTime(Date date) {
        if (date == null) {
            return "";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(date);
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
