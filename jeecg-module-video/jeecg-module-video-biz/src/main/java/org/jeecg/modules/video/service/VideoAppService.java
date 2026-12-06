package org.jeecg.modules.video.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.jeecg.modules.video.entity.CoVideo;
import org.jeecg.modules.video.mapper.CoVideoMapper;
import org.jeecg.modules.video.vo.VideoListVo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 视频公开列表。
 */
@Service
@RequiredArgsConstructor
public class VideoAppService {

    private final CoVideoMapper videoMapper;
    private final IFdUserService userService;
    private final VideoSocialService socialService;

    public IPage<VideoListVo> list(String spaceId, Integer pageNo, Integer pageSize, String sort) {
        int no = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int size = pageSize == null || pageSize < 1 ? 12 : Math.min(pageSize, 50);
        LambdaQueryWrapper<CoVideo> qw = new LambdaQueryWrapper<CoVideo>()
                .eq(CoVideo::getStatus, 1);
        if (StringUtils.isNotBlank(spaceId)) {
            qw.eq(CoVideo::getSpaceId, spaceId);
        }
        if ("hot".equals(sort)) {
            qw.orderByDesc(CoVideo::getViewCount);
        } else {
            qw.orderByDesc(CoVideo::getPublishTime).orderByDesc(CoVideo::getCreateTime);
        }
        IPage<CoVideo> page = videoMapper.selectPage(new Page<>(no, size), qw);

        Set<Long> userIds = new HashSet<>();
        for (CoVideo row : page.getRecords()) {
            if (row.getUserId() != null) {
                userIds.add(row.getUserId());
            }
        }
        Map<Long, FdUser> users = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (FdUser user : userService.listByIds(userIds)) {
                users.put(user.getId(), user);
            }
        }

        List<VideoListVo> records = new ArrayList<>();
        for (CoVideo row : page.getRecords()) {
            FdUser author = users.get(row.getUserId());
            VideoListVo vo = new VideoListVo();
            vo.setId(row.getId());
            vo.setSpaceId(row.getSpaceId());
            vo.setTitle(row.getTitle());
            vo.setCoverUrl(row.getCoverUrl());
            vo.setDurationSec(row.getDurationSec());
            vo.setAccessType(StringUtils.defaultIfBlank(row.getAccessType(), "FREE"));
            vo.setViewCount(row.getViewCount() == null ? 0 : row.getViewCount());
            fillVoteCounts(vo, row);
            vo.setCommentCount(row.getCommentCount() == null ? 0 : row.getCommentCount());
            vo.setUserId(row.getUserId());
            vo.setNickname(author == null ? "码上 Offer" : StringUtils.defaultIfBlank(author.getNickname(), "码上 Offer"));
            vo.setAvatar(author == null ? "" : StringUtils.defaultIfBlank(author.getAvatar(), ""));
            vo.setVideoUrl(row.getVideoUrl());
            vo.setPublishTime(row.getPublishTime() != null ? row.getPublishTime() : row.getCreateTime());
            records.add(vo);
        }
        Page<VideoListVo> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(records);
        return out;
    }

    public VideoListVo detail(String id, String authorization) {
        CoVideo row = videoMapper.selectById(id);
        if (row == null || row.getStatus() == null || row.getStatus() != 1) {
            throw new org.jeecg.common.exception.JeecgBootException("视频不存在");
        }
        videoMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<CoVideo>()
                .eq("id", id)
                .setSql("view_count = view_count + 1"));
        row = videoMapper.selectById(id);
        FdUser author = row.getUserId() == null ? null : userService.getById(row.getUserId());
        VideoListVo vo = toVo(row, author);
        socialService.fillSocialState(vo, authorization);
        return vo;
    }

    /** 前台 UP 主投稿：直接上架，可在播放页看到。 */
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public VideoListVo submit(String authorization, org.jeecg.modules.video.dto.VideoSubmitDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        if (dto == null || StringUtils.isBlank(dto.getTitle())) {
            throw new org.jeecg.common.exception.JeecgBootException("请填写视频标题");
        }
        if (StringUtils.isBlank(dto.getVideoUrl())) {
            throw new org.jeecg.common.exception.JeecgBootException("请先上传视频文件");
        }
        String accessType = StringUtils.defaultIfBlank(dto.getAccessType(), "FREE");
        if (!"FREE".equals(accessType) && !"PLATFORM_VIP".equals(accessType) && !"SPACE_VIP".equals(accessType)) {
            accessType = "FREE";
        }
        Date now = new Date();
        CoVideo row = new CoVideo();
        row.setId(org.jeecg.common.util.IdGeneratorUtil.getSnowflakeNextIdStr());
        row.setUserId(user.getId());
        row.setTitle(StringUtils.abbreviate(dto.getTitle().trim(), 200));
        List<String> tags = new ArrayList<>();
        if (dto.getTags() != null) {
            for (String tag : dto.getTags()) {
                if (tag == null) {
                    continue;
                }
                String cleaned = tag.replace(",", "").trim();
                if (cleaned.isEmpty() || tags.contains(cleaned)) {
                    continue;
                }
                tags.add(StringUtils.abbreviate(cleaned, 20));
                if (tags.size() >= 8) {
                    break;
                }
            }
        }
        row.setTags(String.join(",", tags));
        row.setSummary(StringUtils.abbreviate(StringUtils.defaultString(dto.getSummary()), 500));
        row.setCoverUrl(StringUtils.trimToEmpty(dto.getCoverUrl()));
        row.setVideoUrl(dto.getVideoUrl());
        row.setObjectKey(StringUtils.trimToEmpty(dto.getObjectKey()));
        row.setStorageType(StringUtils.defaultIfBlank(dto.getStorageType(), "rustfs"));
        row.setDurationSec(dto.getDurationSec() == null || dto.getDurationSec() < 0 ? 0 : dto.getDurationSec());
        row.setAccessType(accessType);
        row.setShowLikeDislike(dto.getShowLikeDislike() == null || dto.getShowLikeDislike() == 0 ? 0 : 1);
        row.setAuditStatus("APPROVED");
        row.setAuditVersion(0);
        row.setStatus(1);
        row.setViewCount(0);
        row.setLikeCount(0);
        row.setDislikeCount(0);
        row.setCommentCount(0);
        row.setFavoriteCount(0);
        row.setCreateTime(now);
        row.setUpdateTime(now);
        row.setPublishTime(now);
        videoMapper.insert(row);
        return toVo(row, user);
    }

    private VideoListVo toVo(CoVideo row, FdUser author) {
        VideoListVo vo = new VideoListVo();
        vo.setId(row.getId());
        vo.setSpaceId(row.getSpaceId());
        vo.setTitle(row.getTitle());
        vo.setTags(StringUtils.isBlank(row.getTags())
                ? new ArrayList<>()
                : java.util.Arrays.asList(row.getTags().split(",")));
        vo.setSummary(row.getSummary());
        vo.setCoverUrl(row.getCoverUrl());
        vo.setDurationSec(row.getDurationSec());
        vo.setAccessType(StringUtils.defaultIfBlank(row.getAccessType(), "FREE"));
        vo.setViewCount(row.getViewCount() == null ? 0 : row.getViewCount());
        fillVoteCounts(vo, row);
        vo.setCommentCount(row.getCommentCount() == null ? 0 : row.getCommentCount());
        vo.setFavoriteCount(row.getFavoriteCount() == null ? 0 : row.getFavoriteCount());
        vo.setUserId(row.getUserId());
        vo.setNickname(author == null ? "码上 Offer" : StringUtils.defaultIfBlank(author.getNickname(), "码上 Offer"));
        vo.setAvatar(author == null ? "" : StringUtils.defaultIfBlank(author.getAvatar(), ""));
        vo.setVideoUrl(row.getVideoUrl());
        vo.setPublishTime(row.getPublishTime() != null ? row.getPublishTime() : row.getCreateTime());
        return vo;
    }

    /** UP 主关闭展示时不下发赞踩数。 */
    private static void fillVoteCounts(VideoListVo vo, CoVideo row) {
        int show = row.getShowLikeDislike() == null ? 1 : row.getShowLikeDislike();
        vo.setShowLikeDislike(show);
        if (show == 1) {
            vo.setLikeCount(row.getLikeCount() == null ? 0 : row.getLikeCount());
            vo.setDislikeCount(row.getDislikeCount() == null ? 0 : row.getDislikeCount());
        }
    }
}
