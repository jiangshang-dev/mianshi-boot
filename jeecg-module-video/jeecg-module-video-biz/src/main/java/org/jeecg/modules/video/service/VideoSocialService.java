package org.jeecg.modules.video.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.jeecg.modules.video.dto.VideoCommentPostDTO;
import org.jeecg.modules.video.dto.VideoCommentVoteDTO;
import org.jeecg.modules.video.dto.VideoVoteDTO;
import org.jeecg.modules.video.entity.CoVideo;
import org.jeecg.modules.video.entity.CoVideoAuthorFollow;
import org.jeecg.modules.video.entity.CoVideoComment;
import org.jeecg.modules.video.entity.CoVideoCommentVote;
import org.jeecg.modules.video.entity.CoVideoFavorite;
import org.jeecg.modules.video.entity.CoVideoLike;
import org.jeecg.modules.video.mapper.CoVideoAuthorFollowMapper;
import org.jeecg.modules.video.mapper.CoVideoCommentMapper;
import org.jeecg.modules.video.mapper.CoVideoCommentVoteMapper;
import org.jeecg.modules.video.mapper.CoVideoFavoriteMapper;
import org.jeecg.modules.video.mapper.CoVideoLikeMapper;
import org.jeecg.modules.video.mapper.CoVideoMapper;
import org.jeecg.modules.video.vo.VideoCommentVoteVo;
import org.jeecg.modules.video.vo.VideoCommentVo;
import org.jeecg.modules.video.vo.VideoListVo;
import org.jeecg.modules.video.vo.VideoToggleVo;
import org.jeecg.modules.video.vo.VideoVoteVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

/**
 * 视频点赞/点踩与多级评论。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VideoSocialService {

    public static final int MAX_CONTENT_LEN = 500;

    private final CoVideoMapper videoMapper;
    private final CoVideoLikeMapper videoLikeMapper;
    private final CoVideoFavoriteMapper videoFavoriteMapper;
    private final CoVideoAuthorFollowMapper authorFollowMapper;
    private final CoVideoCommentMapper commentMapper;
    private final CoVideoCommentVoteMapper commentVoteMapper;
    private final IFdUserService userService;

    /** 视频赞/踩，再点一次取消，赞踩互斥。 */
    @Transactional(rollbackFor = Exception.class)
    public VideoVoteVo voteVideo(String videoId, String authorization, VideoVoteDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        CoVideo video = requireVideo(videoId);
        if (isVoteHidden(video)) {
            throw new JeecgBootException("UP 主已关闭该视频的点赞点踩");
        }
        int action = dto == null || dto.getVote() == null ? 0 : dto.getVote();
        if (action != CoVideoLike.LIKE && action != CoVideoLike.DISLIKE) {
            throw new JeecgBootException("无效的点赞操作");
        }
        CoVideoLike existing = videoLikeMapper.selectOne(new LambdaQueryWrapper<CoVideoLike>()
                .eq(CoVideoLike::getVideoId, videoId)
                .eq(CoVideoLike::getUserId, user.getId())
                .last("LIMIT 1"));
        int myVote = 0;
        if (existing == null) {
            CoVideoLike row = new CoVideoLike();
            row.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            row.setVideoId(videoId);
            row.setUserId(user.getId());
            row.setVote(action);
            row.setCreateTime(new Date());
            videoLikeMapper.insert(row);
            bumpVideoCount(videoId, action, 1);
            myVote = action;
        } else if (existing.getVote() != null && existing.getVote() == action) {
            videoLikeMapper.deleteById(existing.getId());
            bumpVideoCount(videoId, action, -1);
        } else {
            int old = existing.getVote() == null ? 0 : existing.getVote();
            existing.setVote(action);
            videoLikeMapper.updateById(existing);
            if (old != 0) {
                bumpVideoCount(videoId, old, -1);
            }
            bumpVideoCount(videoId, action, 1);
            myVote = action;
        }
        CoVideo fresh = videoMapper.selectById(videoId);
        VideoVoteVo vo = new VideoVoteVo();
        vo.setVideoId(videoId);
        vo.setLikeCount(nvl(fresh == null ? null : fresh.getLikeCount()));
        vo.setDislikeCount(nvl(fresh == null ? null : fresh.getDislikeCount()));
        vo.setMyVote(myVote);
        return vo;
    }

    /** 当前用户的视频投票状态，未登录返回 0。 */
    public int myVideoVote(String videoId, String authorization) {
        FdUser me = optionalUser(authorization);
        if (me == null || StringUtils.isBlank(videoId)) {
            return 0;
        }
        CoVideoLike row = videoLikeMapper.selectOne(new LambdaQueryWrapper<CoVideoLike>()
                .eq(CoVideoLike::getVideoId, videoId)
                .eq(CoVideoLike::getUserId, me.getId())
                .last("LIMIT 1"));
        return row == null ? 0 : nvl(row.getVote());
    }

    /** 详情页补齐当前用户的赞踩/收藏/关注状态。 */
    public void fillSocialState(VideoListVo vo, String authorization) {
        FdUser me = optionalUser(authorization);
        vo.setFavoriteCount(nvl(vo.getFavoriteCount()));
        vo.setAuthorFollowerCount((int) followerCount(vo.getUserId()));
        boolean favorited = false;
        boolean followed = false;
        int myVote = 0;
        if (me != null) {
            favorited = videoFavoriteMapper.selectCount(new LambdaQueryWrapper<CoVideoFavorite>()
                    .eq(CoVideoFavorite::getVideoId, vo.getId())
                    .eq(CoVideoFavorite::getUserId, me.getId())) > 0;
            if (vo.getUserId() != null && vo.getUserId() > 0) {
                followed = authorFollowMapper.selectCount(new LambdaQueryWrapper<CoVideoAuthorFollow>()
                        .eq(CoVideoAuthorFollow::getUserId, me.getId())
                        .eq(CoVideoAuthorFollow::getTargetUserId, vo.getUserId())) > 0;
            }
            if (vo.getShowLikeDislike() != null && vo.getShowLikeDislike() == 1) {
                myVote = myVideoVote(vo.getId(), authorization);
            }
        }
        vo.setFavorited(favorited);
        vo.setFollowed(followed);
        vo.setMyVote(myVote);
    }

    /** 收藏/取消收藏。 */
    @Transactional(rollbackFor = Exception.class)
    public VideoToggleVo toggleFavorite(String videoId, String authorization) {
        FdUser user = userService.requireActiveUser(authorization);
        requireVideo(videoId);
        CoVideoFavorite existing = videoFavoriteMapper.selectOne(new LambdaQueryWrapper<CoVideoFavorite>()
                .eq(CoVideoFavorite::getVideoId, videoId)
                .eq(CoVideoFavorite::getUserId, user.getId())
                .last("LIMIT 1"));
        boolean on;
        if (existing == null) {
            CoVideoFavorite row = new CoVideoFavorite();
            row.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            row.setVideoId(videoId);
            row.setUserId(user.getId());
            row.setCreateTime(new Date());
            videoFavoriteMapper.insert(row);
            bumpFavoriteCount(videoId, 1);
            on = true;
        } else {
            videoFavoriteMapper.deleteById(existing.getId());
            bumpFavoriteCount(videoId, -1);
            on = false;
        }
        CoVideo fresh = videoMapper.selectById(videoId);
        VideoToggleVo vo = new VideoToggleVo();
        vo.setOn(on);
        vo.setCount(nvl(fresh == null ? null : fresh.getFavoriteCount()));
        return vo;
    }

    /** 关注/取消关注 UP 主。 */
    @Transactional(rollbackFor = Exception.class)
    public VideoToggleVo toggleFollow(String videoId, String authorization) {
        FdUser user = userService.requireActiveUser(authorization);
        CoVideo video = requireVideo(videoId);
        Long target = video.getUserId();
        if (target == null || target <= 0) {
            throw new JeecgBootException("该视频暂不支持关注 UP 主");
        }
        if (target.equals(user.getId())) {
            throw new JeecgBootException("不能关注自己");
        }
        CoVideoAuthorFollow existing = authorFollowMapper.selectOne(new LambdaQueryWrapper<CoVideoAuthorFollow>()
                .eq(CoVideoAuthorFollow::getUserId, user.getId())
                .eq(CoVideoAuthorFollow::getTargetUserId, target)
                .last("LIMIT 1"));
        boolean on;
        if (existing == null) {
            CoVideoAuthorFollow row = new CoVideoAuthorFollow();
            row.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            row.setUserId(user.getId());
            row.setTargetUserId(target);
            row.setCreateTime(new Date());
            authorFollowMapper.insert(row);
            on = true;
        } else {
            authorFollowMapper.deleteById(existing.getId());
            on = false;
        }
        VideoToggleVo vo = new VideoToggleVo();
        vo.setOn(on);
        vo.setFollowerCount((int) followerCount(target));
        vo.setCount(vo.getFollowerCount());
        return vo;
    }

    private long followerCount(Long targetUserId) {
        if (targetUserId == null || targetUserId <= 0) {
            return 0;
        }
        return authorFollowMapper.selectCount(new LambdaQueryWrapper<CoVideoAuthorFollow>()
                .eq(CoVideoAuthorFollow::getTargetUserId, targetUserId));
    }

    private void bumpFavoriteCount(String videoId, int delta) {
        videoMapper.update(null, new UpdateWrapper<CoVideo>()
                .eq("id", videoId)
                .setSql("favorite_count = GREATEST(IFNULL(favorite_count, 0) + (" + delta + "), 0)"));
    }

    /** 视频评论树（B 站式多级）。 */
    public List<VideoCommentVo> listComments(String videoId, String authorization) {
        requireVideo(videoId);
        FdUser me = optionalUser(authorization);
        List<CoVideoComment> rows = commentMapper.selectList(new LambdaQueryWrapper<CoVideoComment>()
                .eq(CoVideoComment::getVideoId, videoId)
                .eq(CoVideoComment::getStatus, CoVideoComment.STATUS_PUBLIC)
                .orderByAsc(CoVideoComment::getCreateTime));
        if (rows.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, FdUser> users = loadUsers(rows);
        Map<String, Integer> myVotes = loadMyVotes(me, rows);
        List<VideoCommentVo> tree = toTree(rows, users, me, myVotes);
        for (VideoCommentVo vo : tree) {
            fillReplyCount(vo);
        }
        return tree;
    }

    /** 发表评论或回复。 */
    @Transactional(rollbackFor = Exception.class)
    public VideoCommentVo postComment(String videoId, String authorization, VideoCommentPostDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        requireVideo(videoId);
        if (dto == null || StringUtils.isBlank(dto.getContent())) {
            throw new JeecgBootException("请填写评论内容");
        }
        String content = dto.getContent().trim();
        if (content.length() > MAX_CONTENT_LEN) {
            throw new JeecgBootException("评论最多 " + MAX_CONTENT_LEN + " 字");
        }
        CoVideoComment parent = null;
        if (StringUtils.isNotBlank(dto.getParentId())) {
            parent = commentMapper.selectById(dto.getParentId());
            if (parent == null || !videoId.equals(parent.getVideoId())
                    || parent.getStatus() == null || parent.getStatus() != CoVideoComment.STATUS_PUBLIC) {
                throw new JeecgBootException("回复的评论不存在");
            }
        }
        Date now = new Date();
        CoVideoComment row = new CoVideoComment();
        row.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        row.setVideoId(videoId);
        row.setUserId(user.getId());
        row.setContent(content);
        row.setStatus(CoVideoComment.STATUS_PUBLIC);
        row.setLikeCount(0);
        row.setDislikeCount(0);
        row.setCreateTime(now);
        row.setUpdateTime(now);
        if (parent != null) {
            row.setParentId(parent.getId());
            row.setRootId(StringUtils.defaultIfBlank(parent.getRootId(), parent.getId()));
            row.setReplyToUserId(parent.getUserId());
            row.setReplyToNickname(displayName(userService.getById(parent.getUserId())));
        }
        commentMapper.insert(row);
        if (parent == null) {
            row.setRootId(row.getId());
            commentMapper.updateById(row);
        }
        bumpVideoCommentCount(videoId, 1);

        Map<Long, FdUser> users = new HashMap<>();
        users.put(user.getId(), user);
        VideoCommentVo vo = toVo(row, users, user, 0);
        vo.setMine(true);
        return vo;
    }

    /** 评论赞/踩，再点一次取消。 */
    @Transactional(rollbackFor = Exception.class)
    public VideoCommentVoteVo voteComment(String authorization, VideoCommentVoteDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        if (dto == null || StringUtils.isBlank(dto.getCommentId())) {
            throw new JeecgBootException("评论不存在");
        }
        int action = dto.getVote() == null ? 0 : dto.getVote();
        if (action != CoVideoCommentVote.LIKE && action != CoVideoCommentVote.DISLIKE) {
            throw new JeecgBootException("无效的点赞操作");
        }
        CoVideoComment comment = commentMapper.selectById(dto.getCommentId());
        if (comment == null) {
            throw new JeecgBootException("评论不存在");
        }
        CoVideoCommentVote existing = commentVoteMapper.selectOne(new LambdaQueryWrapper<CoVideoCommentVote>()
                .eq(CoVideoCommentVote::getCommentId, dto.getCommentId())
                .eq(CoVideoCommentVote::getUserId, user.getId())
                .last("LIMIT 1"));
        int myVote = 0;
        if (existing == null) {
            CoVideoCommentVote row = new CoVideoCommentVote();
            row.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            row.setCommentId(dto.getCommentId());
            row.setUserId(user.getId());
            row.setVote(action);
            row.setCreateTime(new Date());
            commentVoteMapper.insert(row);
            bumpCommentCount(dto.getCommentId(), action, 1);
            myVote = action;
        } else if (existing.getVote() != null && existing.getVote() == action) {
            commentVoteMapper.deleteById(existing.getId());
            bumpCommentCount(dto.getCommentId(), action, -1);
        } else {
            int old = existing.getVote() == null ? 0 : existing.getVote();
            existing.setVote(action);
            commentVoteMapper.updateById(existing);
            if (old != 0) {
                bumpCommentCount(dto.getCommentId(), old, -1);
            }
            bumpCommentCount(dto.getCommentId(), action, 1);
            myVote = action;
        }
        CoVideoComment fresh = commentMapper.selectById(dto.getCommentId());
        VideoCommentVoteVo result = new VideoCommentVoteVo();
        result.setCommentId(dto.getCommentId());
        result.setLikeCount(nvl(fresh == null ? null : fresh.getLikeCount()));
        result.setDislikeCount(nvl(fresh == null ? null : fresh.getDislikeCount()));
        result.setMyVote(myVote);
        return result;
    }

    /** 删除自己的评论及全部子回复。 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteOwn(String authorization, String id) {
        FdUser user = userService.requireActiveUser(authorization);
        CoVideoComment row = StringUtils.isBlank(id) ? null : commentMapper.selectById(id);
        if (row == null) {
            throw new JeecgBootException("评论不存在");
        }
        if (row.getUserId() == null || !row.getUserId().equals(user.getId())) {
            throw new JeecgBootException("只能删除自己的评论");
        }
        List<CoVideoComment> all = commentMapper.selectList(new LambdaQueryWrapper<CoVideoComment>()
                .eq(CoVideoComment::getVideoId, row.getVideoId()));
        List<CoVideoComment> related = collectSelfAndDescendants(all, id);
        if (related.isEmpty()) {
            related = List.of(row);
        }
        List<String> ids = new ArrayList<>();
        for (CoVideoComment item : related) {
            ids.add(item.getId());
        }
        commentVoteMapper.delete(new LambdaQueryWrapper<CoVideoCommentVote>()
                .in(CoVideoCommentVote::getCommentId, ids));
        for (String commentId : ids) {
            commentMapper.deleteById(commentId);
        }
        bumpVideoCommentCount(row.getVideoId(), -related.size());
        log.info("视频评论自删 id={} user={} video={} deleted={}", id, user.getId(), row.getVideoId(), related.size());
    }

    private CoVideo requireVideo(String videoId) {
        CoVideo video = StringUtils.isBlank(videoId) ? null : videoMapper.selectById(videoId);
        if (video == null || video.getStatus() == null || video.getStatus() != 1) {
            throw new JeecgBootException("视频不存在");
        }
        return video;
    }

    private static boolean isVoteHidden(CoVideo video) {
        return video.getShowLikeDislike() != null && video.getShowLikeDislike() == 0;
    }

    private void bumpVideoCount(String videoId, int vote, int delta) {
        String column = vote == CoVideoLike.LIKE ? "like_count" : "dislike_count";
        videoMapper.update(null, new UpdateWrapper<CoVideo>()
                .eq("id", videoId)
                .setSql(column + " = GREATEST(IFNULL(" + column + ", 0) + (" + delta + "), 0)"));
    }

    private void bumpVideoCommentCount(String videoId, int delta) {
        videoMapper.update(null, new UpdateWrapper<CoVideo>()
                .eq("id", videoId)
                .setSql("comment_count = GREATEST(IFNULL(comment_count, 0) + (" + delta + "), 0)"));
    }

    private void bumpCommentCount(String commentId, int vote, int delta) {
        String column = vote == CoVideoCommentVote.LIKE ? "like_count" : "dislike_count";
        commentMapper.update(null, new UpdateWrapper<CoVideoComment>()
                .eq("id", commentId)
                .setSql(column + " = GREATEST(IFNULL(" + column + ", 0) + (" + delta + "), 0)"));
    }

    private List<VideoCommentVo> toTree(List<CoVideoComment> rows, Map<Long, FdUser> users,
                                        FdUser me, Map<String, Integer> myVotes) {
        Map<String, VideoCommentVo> byId = new HashMap<>();
        List<VideoCommentVo> roots = new ArrayList<>();
        for (CoVideoComment row : rows) {
            byId.put(row.getId(), toVo(row, users, me, myVotes.getOrDefault(row.getId(), 0)));
        }
        for (CoVideoComment row : rows) {
            VideoCommentVo vo = byId.get(row.getId());
            if (StringUtils.isBlank(row.getParentId())) {
                roots.add(vo);
                continue;
            }
            VideoCommentVo parent = byId.get(row.getParentId());
            if (parent != null) {
                parent.getReplies().add(vo);
                continue;
            }
            VideoCommentVo root = byId.get(StringUtils.defaultIfBlank(row.getRootId(), row.getParentId()));
            if (root != null && !root.getId().equals(vo.getId())) {
                root.getReplies().add(vo);
            } else {
                roots.add(vo);
            }
        }
        return roots;
    }

    private VideoCommentVo toVo(CoVideoComment row, Map<Long, FdUser> users, FdUser me, int myVote) {
        VideoCommentVo vo = new VideoCommentVo();
        vo.setId(row.getId());
        vo.setVideoId(row.getVideoId());
        vo.setUserId(row.getUserId());
        vo.setMine(me != null && row.getUserId() != null && row.getUserId().equals(me.getId()));
        FdUser author = users.get(row.getUserId());
        vo.setNickname(displayName(author));
        vo.setAvatar(author == null ? "" : StringUtils.defaultString(author.getAvatar()));
        vo.setParentId(row.getParentId());
        vo.setRootId(row.getRootId());
        vo.setReplyToNickname(row.getReplyToNickname());
        vo.setContent(row.getContent());
        vo.setCreateTime(formatTime(row.getCreateTime()));
        vo.setLikeCount(nvl(row.getLikeCount()));
        vo.setDislikeCount(nvl(row.getDislikeCount()));
        vo.setMyVote(myVote);
        vo.setReplyCount(0);
        return vo;
    }

    private Map<String, Integer> loadMyVotes(FdUser me, List<CoVideoComment> rows) {
        Map<String, Integer> map = new HashMap<>();
        if (me == null) {
            return map;
        }
        Set<String> ids = new HashSet<>();
        for (CoVideoComment row : rows) {
            ids.add(row.getId());
        }
        List<CoVideoCommentVote> votes = commentVoteMapper.selectList(new LambdaQueryWrapper<CoVideoCommentVote>()
                .eq(CoVideoCommentVote::getUserId, me.getId())
                .in(CoVideoCommentVote::getCommentId, ids));
        for (CoVideoCommentVote vote : votes) {
            map.put(vote.getCommentId(), nvl(vote.getVote()));
        }
        return map;
    }

    private int fillReplyCount(VideoCommentVo vo) {
        if (vo.getReplies() == null || vo.getReplies().isEmpty()) {
            vo.setReplyCount(0);
            return 0;
        }
        int count = 0;
        for (VideoCommentVo child : vo.getReplies()) {
            count += 1 + fillReplyCount(child);
        }
        vo.setReplyCount(count);
        return count;
    }

    private Map<Long, FdUser> loadUsers(List<CoVideoComment> rows) {
        Set<Long> ids = new HashSet<>();
        for (CoVideoComment row : rows) {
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

    private static List<CoVideoComment> collectSelfAndDescendants(List<CoVideoComment> all, String id) {
        Map<String, List<CoVideoComment>> byParent = new HashMap<>();
        CoVideoComment self = null;
        for (CoVideoComment item : all) {
            if (id.equals(item.getId())) {
                self = item;
            }
            if (StringUtils.isNotBlank(item.getParentId())) {
                byParent.computeIfAbsent(item.getParentId(), k -> new ArrayList<>()).add(item);
            }
        }
        List<CoVideoComment> related = new ArrayList<>();
        if (self != null) {
            related.add(self);
        }
        Deque<String> stack = new ArrayDeque<>();
        stack.push(id);
        while (!stack.isEmpty()) {
            List<CoVideoComment> kids = byParent.get(stack.pop());
            if (kids == null) {
                continue;
            }
            for (CoVideoComment kid : kids) {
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

    private static String displayName(FdUser user) {
        if (user == null) {
            return "用户";
        }
        return StringUtils.defaultIfBlank(user.getNickname(), StringUtils.defaultIfBlank(user.getUsername(), "用户"));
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
