package org.jeecg.modules.mianshi.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.base.moderation.AliyunContentModerationService;
import org.jeecg.modules.base.moderation.ContentAuditMessage;
import org.jeecg.modules.base.moderation.ContentAuditPublisher;
import org.jeecg.modules.base.moderation.ModerationResult;
import org.jeecg.modules.mianshi.entity.CoAppUser;
import org.jeecg.modules.mianshi.entity.CoQuestionComment;
import org.jeecg.modules.mianshi.entity.CoQuestionCommentVote;
import org.jeecg.modules.mianshi.mapper.CoQuestionCommentMapper;
import org.jeecg.modules.mianshi.mapper.CoQuestionCommentVoteMapper;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.jeecg.modules.mianshi.vo.CommentAdminDetailVo;
import org.jeecg.modules.mianshi.vo.CommentAppVo;
import org.jeecg.modules.mianshi.vo.CommentPostRequest;
import org.jeecg.modules.mianshi.vo.CommentVoteRequest;
import org.jeecg.modules.mianshi.vo.CommentVoteResult;
import org.jeecg.modules.mianshi.vo.CommentVoteRow;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class CoQuestionCommentService extends ServiceImpl<CoQuestionCommentMapper, CoQuestionComment> {

    public static final int MAX_CONTENT_LEN = 500;

    private final AliyunContentModerationService moderationService;
    private final ContentAuditPublisher contentAuditPublisher;
    private final CommentUserGuardService commentGuardService;
    private final CoAppSettingService appSettingService;
    private final CoAppUserService appUserService;
    private final CoQuestionCommentVoteMapper voteMapper;

    public List<CommentAppVo> listForApp(String questionId, String userId) {
        if (!appSettingService.isCommentEnabled() || StringUtils.isBlank(questionId)) {
            return List.of();
        }
        LambdaQueryWrapper<CoQuestionComment> qw = new LambdaQueryWrapper<CoQuestionComment>()
                .eq(CoQuestionComment::getQuestionId, questionId)
                .and(w -> {
                    w.eq(CoQuestionComment::getStatus, CoQuestionComment.STATUS_PUBLIC);
                    if (StringUtils.isNotBlank(userId)) {
                        w.or(inner -> inner.eq(CoQuestionComment::getUserId, userId)
                                .in(CoQuestionComment::getStatus, CoQuestionComment.STATUS_REJECTED,
                                        CoQuestionComment.STATUS_PENDING));
                    }
                })
                .orderByAsc(CoQuestionComment::getCreateTime);
        List<CoQuestionComment> rows = list(qw);
        fillUsers(rows);
        List<CommentAppVo> tree = toTree(rows);
        fillRejectHints(tree, userId);
        fillVotes(tree, questionId, userId);
        return tree;
    }

    @Transactional(rollbackFor = Exception.class)
    public CommentAppVo post(CommentPostRequest req) {
        if (req == null || StringUtils.isBlank(req.getUserId()) || StringUtils.isBlank(req.getQuestionId())
                || StringUtils.isBlank(req.getContent())) {
            throw new IllegalArgumentException("请先登录并填写评论内容");
        }
        String content = req.getContent().trim();
        if (content.length() == 0) {
            throw new IllegalArgumentException("评论不能为空");
        }
        if (content.length() > MAX_CONTENT_LEN) {
            throw new IllegalArgumentException("评论最多 " + MAX_CONTENT_LEN + " 字");
        }
        appSettingService.assertCommentOpen();
        if (!commentGuardService.isEnabled(req.getUserId())) {
            throw new IllegalStateException(commentGuardService.disabledMessage());
        }

        CoQuestionComment parent = null;
        if (StringUtils.isNotBlank(req.getParentId())) {
            parent = getById(req.getParentId());
            if (parent == null || !req.getQuestionId().equals(parent.getQuestionId())) {
                throw new IllegalArgumentException("回复的评论不存在");
            }
            if (parent.getStatus() == null || parent.getStatus() != CoQuestionComment.STATUS_PUBLIC) {
                throw new IllegalArgumentException("该评论审核中或未通过，无法回复");
            }
        }

        Date now = new Date();
        CoQuestionComment row = new CoQuestionComment();
        row.setId(MianshiIds.snowflake());
        row.setQuestionId(req.getQuestionId());
        row.setUserId(req.getUserId());
        row.setContent(content);
        row.setStatus(CoQuestionComment.STATUS_PENDING);
        row.setLikeCount(0);
        row.setDislikeCount(0);
        row.setCreateTime(now);
        row.setUpdateTime(now);
        if (parent != null) {
            row.setParentId(parent.getId());
            row.setRootId(StringUtils.defaultIfBlank(parent.getRootId(), parent.getId()));
            row.setReplyToUserId(parent.getUserId());
            CoAppUser parentUser = appUserService.getById(parent.getUserId());
            row.setReplyToNickname(parentUser != null
                    ? StringUtils.defaultIfBlank(parentUser.getNickname(), parentUser.getUsername())
                    : "用户");
        }
        save(row);
        if (parent == null) {
            row.setRootId(row.getId());
            updateById(row);
        }
        enqueueAudit(row.getId());
        fillUsers(List.of(row));
        CommentAppVo vo = toVo(row);
        vo.setHint(ContentAuditMessage.HINT_PENDING);
        vo.setLikeCount(0);
        vo.setDislikeCount(0);
        vo.setMyVote(0);
        vo.setReplyCount(0);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public CommentVoteResult vote(CommentVoteRequest req) {
        appSettingService.assertCommentOpen();
        if (req == null || StringUtils.isBlank(req.getUserId()) || StringUtils.isBlank(req.getCommentId())) {
            throw new IllegalArgumentException("请先登录");
        }
        int action = req.getVote() == null ? 0 : req.getVote();
        if (action != CoQuestionCommentVote.LIKE && action != CoQuestionCommentVote.DISLIKE) {
            throw new IllegalArgumentException("无效的点赞操作");
        }
        CoQuestionComment comment = getById(req.getCommentId());
        if (comment == null) {
            throw new IllegalArgumentException("评论不存在");
        }
        CoQuestionCommentVote existing = voteMapper.findOne(req.getUserId(), req.getCommentId());
        int myVote = 0;
        Date now = new Date();
        if (existing == null) {
            CoQuestionCommentVote row = new CoQuestionCommentVote();
            row.setId(MianshiIds.snowflake());
            row.setCommentId(req.getCommentId());
            row.setUserId(req.getUserId());
            row.setVote(action);
            row.setCreateTime(now);
            voteMapper.insert(row);
            bumpCount(req.getCommentId(), action, 1);
            myVote = action;
        } else if (existing.getVote() != null && existing.getVote() == action) {
            voteMapper.deleteById(existing.getId());
            bumpCount(req.getCommentId(), action, -1);
            myVote = 0;
        } else {
            int old = existing.getVote() == null ? 0 : existing.getVote();
            existing.setVote(action);
            voteMapper.updateById(existing);
            if (old != 0) {
                bumpCount(req.getCommentId(), old, -1);
            }
            bumpCount(req.getCommentId(), action, 1);
            myVote = action;
        }
        CoQuestionComment fresh = getById(req.getCommentId());
        CommentVoteResult result = new CommentVoteResult();
        result.setCommentId(req.getCommentId());
        result.setLikeCount(nvl(fresh == null ? null : fresh.getLikeCount()));
        result.setDislikeCount(nvl(fresh == null ? null : fresh.getDislikeCount()));
        result.setMyVote(myVote);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteWithReplies(String id) {
        if (StringUtils.isBlank(id)) {
            return;
        }
        CoQuestionComment row = getById(id);
        if (row == null) {
            return;
        }
        List<CoQuestionComment> related;
        if (StringUtils.isBlank(row.getParentId()) || id.equals(row.getRootId())) {
            related = list(new LambdaQueryWrapper<CoQuestionComment>()
                    .eq(CoQuestionComment::getId, id)
                    .or()
                    .eq(CoQuestionComment::getRootId, id));
        } else {
            String rootId = StringUtils.defaultIfBlank(row.getRootId(), row.getId());
            List<CoQuestionComment> thread = list(new LambdaQueryWrapper<CoQuestionComment>()
                    .eq(CoQuestionComment::getId, rootId)
                    .or()
                    .eq(CoQuestionComment::getRootId, rootId));
            related = collectSelfAndDescendants(thread, id);
            if (related.isEmpty()) {
                related = List.of(row);
            }
        }
        List<String> ids = new ArrayList<>();
        for (CoQuestionComment item : related) {
            ids.add(item.getId());
        }
        if (!ids.isEmpty()) {
            voteMapper.delete(new LambdaQueryWrapper<CoQuestionCommentVote>()
                    .in(CoQuestionCommentVote::getCommentId, ids));
        }
        removeByIds(ids);
    }

    public void fillUsers(List<CoQuestionComment> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Map<String, CoAppUser> cache = new HashMap<>();
        for (CoQuestionComment row : rows) {
            CoAppUser user = cache.computeIfAbsent(row.getUserId(), appUserService::getById);
            if (user != null) {
                row.setNickname(StringUtils.defaultIfBlank(user.getNickname(),
                        StringUtils.defaultIfBlank(user.getUsername(), "用户")));
                row.setAvatar(StringUtils.defaultString(user.getAvatar()));
            } else {
                row.setNickname("用户");
                row.setAvatar("");
            }
        }
    }

    public IPage<CoQuestionComment> pageAdminTree(QueryWrapper<CoQuestionComment> qw, Integer pageNo, Integer pageSize) {
        int safePage = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safeSize = pageSize == null || pageSize < 1 ? 10 : pageSize;
        List<CoQuestionComment> matched = list(qw);
        LinkedHashSet<String> rootIds = new LinkedHashSet<>();
        for (CoQuestionComment row : matched) {
            if (isRootComment(row)) {
                rootIds.add(row.getId());
            } else {
                rootIds.add(StringUtils.defaultIfBlank(row.getRootId(), row.getId()));
            }
        }
        List<String> rootIdList = new ArrayList<>(rootIds);
        int total = rootIdList.size();
        int from = Math.min((safePage - 1) * safeSize, total);
        int to = Math.min(from + safeSize, total);
        List<String> pageRootIds = from >= to ? List.of() : rootIdList.subList(from, to);
        Page<CoQuestionComment> page = new Page<>(safePage, safeSize, total);
        if (pageRootIds.isEmpty()) {
            page.setRecords(List.of());
            return page;
        }
        List<CoQuestionComment> threadRows = list(new LambdaQueryWrapper<CoQuestionComment>()
                .and(w -> w.in(CoQuestionComment::getId, pageRootIds)
                        .or()
                        .in(CoQuestionComment::getRootId, pageRootIds))
                .orderByAsc(CoQuestionComment::getCreateTime));
        fillUsers(threadRows);
        page.setRecords(toEntityTree(threadRows, pageRootIds));
        return page;
    }

    public CommentAdminDetailVo getAdminDetail(String id) {
        CoQuestionComment comment = getById(id);
        if (comment == null) {
            return null;
        }
        fillUsers(List.of(comment));
        String rootId = StringUtils.defaultIfBlank(comment.getRootId(), comment.getId());
        List<CoQuestionComment> threadRows = list(new LambdaQueryWrapper<CoQuestionComment>()
                .and(w -> w.eq(CoQuestionComment::getId, rootId)
                        .or()
                        .eq(CoQuestionComment::getRootId, rootId))
                .orderByAsc(CoQuestionComment::getCreateTime));
        fillUsers(threadRows);
        List<CoQuestionComment> trees = toEntityTree(threadRows, List.of(rootId));
        CommentAdminDetailVo vo = new CommentAdminDetailVo();
        vo.setComment(comment);
        vo.setThread(trees.isEmpty() ? comment : trees.get(0));
        return vo;
    }

    private List<CoQuestionComment> toEntityTree(List<CoQuestionComment> rows, List<String> rootOrder) {
        Map<String, CoQuestionComment> byId = new HashMap<>();
        for (CoQuestionComment row : rows) {
            row.setChildren(new ArrayList<>());
            byId.put(row.getId(), row);
        }
        for (CoQuestionComment row : rows) {
            if (isRootComment(row)) {
                continue;
            }
            CoQuestionComment parent = byId.get(row.getParentId());
            if (parent != null) {
                parent.getChildren().add(row);
            } else {
                CoQuestionComment root = byId.get(StringUtils.defaultIfBlank(row.getRootId(), row.getParentId()));
                if (root != null && root != row) {
                    root.getChildren().add(row);
                }
            }
        }
        List<CoQuestionComment> roots = new ArrayList<>();
        for (String id : rootOrder) {
            CoQuestionComment root = byId.get(id);
            if (root != null) {
                roots.add(root);
            }
        }
        for (CoQuestionComment root : roots) {
            fillReplyCount(root);
        }
        nullEmptyChildren(roots);
        return roots;
    }

    private static boolean isRootComment(CoQuestionComment row) {
        return StringUtils.isBlank(row.getParentId()) || row.getId().equals(row.getRootId());
    }

    private static int fillReplyCount(CoQuestionComment node) {
        if (node.getChildren() == null || node.getChildren().isEmpty()) {
            node.setReplyCount(0);
            return 0;
        }
        int n = node.getChildren().size();
        for (CoQuestionComment child : node.getChildren()) {
            n += fillReplyCount(child);
        }
        node.setReplyCount(n);
        return n;
    }

    private static void nullEmptyChildren(List<CoQuestionComment> nodes) {
        if (nodes == null) {
            return;
        }
        for (CoQuestionComment node : nodes) {
            if (node.getChildren() == null || node.getChildren().isEmpty()) {
                node.setChildren(null);
            } else {
                nullEmptyChildren(node.getChildren());
            }
        }
    }

    private static List<CoQuestionComment> collectSelfAndDescendants(List<CoQuestionComment> all, String id) {
        Map<String, List<CoQuestionComment>> byParent = new HashMap<>();
        CoQuestionComment self = null;
        for (CoQuestionComment item : all) {
            if (id.equals(item.getId())) {
                self = item;
            }
            if (StringUtils.isNotBlank(item.getParentId())) {
                byParent.computeIfAbsent(item.getParentId(), k -> new ArrayList<>()).add(item);
            }
        }
        List<CoQuestionComment> related = new ArrayList<>();
        if (self != null) {
            related.add(self);
        }
        Deque<String> stack = new ArrayDeque<>();
        stack.push(id);
        while (!stack.isEmpty()) {
            List<CoQuestionComment> kids = byParent.get(stack.pop());
            if (kids == null) {
                continue;
            }
            for (CoQuestionComment kid : kids) {
                related.add(kid);
                stack.push(kid.getId());
            }
        }
        return related;
    }

    private List<CommentAppVo> toTree(List<CoQuestionComment> rows) {
        Map<String, CommentAppVo> byId = new HashMap<>();
        List<CommentAppVo> roots = new ArrayList<>();
        for (CoQuestionComment row : rows) {
            byId.put(row.getId(), toVo(row));
        }
        for (CoQuestionComment row : rows) {
            CommentAppVo vo = byId.get(row.getId());
            if (StringUtils.isBlank(row.getParentId()) || row.getId().equals(row.getRootId())) {
                roots.add(vo);
            } else {
                CommentAppVo parent = byId.get(row.getParentId());
                if (parent != null) {
                    if (parent.getReplies() == null) {
                        parent.setReplies(new ArrayList<>());
                    }
                    parent.getReplies().add(vo);
                } else {
                    CommentAppVo root = byId.get(StringUtils.defaultIfBlank(row.getRootId(), row.getParentId()));
                    if (root != null) {
                        root.getReplies().add(vo);
                    } else {
                        roots.add(vo);
                    }
                }
            }
        }
        return roots;
    }

    private CommentAppVo toVo(CoQuestionComment row) {
        CommentAppVo vo = new CommentAppVo();
        vo.setId(row.getId());
        vo.setQuestionId(row.getQuestionId());
        vo.setUserId(row.getUserId());
        vo.setNickname(StringUtils.defaultIfBlank(row.getNickname(), "用户"));
        vo.setAvatar(StringUtils.defaultString(row.getAvatar()));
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

    private void fillVotes(List<CommentAppVo> tree, String questionId, String viewerId) {
        Map<String, Integer> mine = new HashMap<>();
        if (StringUtils.isNotBlank(viewerId) && StringUtils.isNotBlank(questionId)) {
            List<CommentVoteRow> rows = voteMapper.findUserVotes(viewerId, questionId);
            if (rows != null) {
                for (CommentVoteRow row : rows) {
                    if (row.getCommentId() != null) {
                        mine.put(row.getCommentId(), nvl(row.getVote()));
                    }
                }
            }
        }
        applyVotes(tree, mine);
    }

    private void applyVotes(List<CommentAppVo> nodes, Map<String, Integer> mine) {
        if (nodes == null) {
            return;
        }
        for (CommentAppVo vo : nodes) {
            vo.setLikeCount(nvl(vo.getLikeCount()));
            vo.setDislikeCount(nvl(vo.getDislikeCount()));
            vo.setMyVote(mine.getOrDefault(vo.getId(), 0));
            applyVotes(vo.getReplies(), mine);
            vo.setReplyCount(countDescendants(vo));
        }
    }

    private static int countDescendants(CommentAppVo vo) {
        if (vo.getReplies() == null || vo.getReplies().isEmpty()) {
            return 0;
        }
        int n = vo.getReplies().size();
        for (CommentAppVo child : vo.getReplies()) {
            n += countDescendants(child);
        }
        return n;
    }

    public void auditComment(String id) {
        CoQuestionComment row = getById(id);
        if (row == null || row.getStatus() == null || row.getStatus() != CoQuestionComment.STATUS_PENDING) {
            return;
        }
        ModerationResult moderate = moderationService.moderate(StringUtils.defaultString(row.getContent()));
        if (moderate.isReject()) {
            String reason = readableRejectReason(moderate);
            row.setStatus(CoQuestionComment.STATUS_REJECTED);
            row.setRejectReason(reason);
            row.setUpdateTime(new Date());
            updateById(row);
            if (StringUtils.isNotBlank(row.getUserId())) {
                commentGuardService.onRejected(row.getUserId(), reason);
            }
            log.info("题目评论审核拒绝 id={}", id);
            return;
        }
        row.setStatus(CoQuestionComment.STATUS_PUBLIC);
        row.setRejectReason(null);
        row.setUpdateTime(new Date());
        updateById(row);
        log.info("题目评论审核通过 id={}", id);
    }

    private void enqueueAudit(String id) {
        Runnable task = () -> {
            try {
                contentAuditPublisher.submit(ContentAuditMessage.QUESTION_COMMENT, id);
            } catch (Exception e) {
                log.warn("题目评论审核入队失败，改为同步 id={}", id, e);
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
        if (vote == CoQuestionCommentVote.LIKE) {
            voteMapper.addLike(commentId, delta);
        } else if (vote == CoQuestionCommentVote.DISLIKE) {
            voteMapper.addDislike(commentId, delta);
        }
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private void fillRejectHints(List<CommentAppVo> nodes, String viewerId) {
        if (nodes == null || StringUtils.isBlank(viewerId)) {
            return;
        }
        for (CommentAppVo vo : nodes) {
            if (vo.getStatus() != null && viewerId.equals(vo.getUserId())) {
                if (vo.getStatus() == CoQuestionComment.STATUS_REJECTED) {
                    vo.setHint(commentGuardService.hintForExisting(viewerId, vo.getRejectReason()));
                } else if (vo.getStatus() == CoQuestionComment.STATUS_PENDING) {
                    vo.setHint(ContentAuditMessage.HINT_PENDING);
                }
            }
            fillRejectHints(vo.getReplies(), viewerId);
        }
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
}
