package org.jeecg.modules.video.controller.app;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.video.dto.VideoCommentPostDTO;
import org.jeecg.modules.video.dto.VideoCommentVoteDTO;
import org.jeecg.modules.video.dto.VideoSubmitDTO;
import org.jeecg.modules.video.dto.VideoVoteDTO;
import org.jeecg.modules.video.service.VideoAppService;
import org.jeecg.modules.video.service.VideoSocialService;
import org.jeecg.modules.video.vo.VideoCommentVoteVo;
import org.jeecg.modules.video.vo.VideoCommentVo;
import org.jeecg.modules.video.vo.VideoListVo;
import org.jeecg.modules.video.vo.VideoToggleVo;
import org.jeecg.modules.video.vo.VideoVoteVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "码上Offer-视频")
@RestController
@RequestMapping("/api/videos")
@RequiredArgsConstructor
public class VideoAppController {

    private final VideoAppService videoAppService;
    private final VideoSocialService videoSocialService;

    @Operation(summary = "视频列表")
    @GetMapping
    public Result<IPage<VideoListVo>> list(@RequestParam(required = false) String spaceId,
                                           @RequestParam(defaultValue = "1") Integer pageNo,
                                           @RequestParam(defaultValue = "12") Integer pageSize,
                                           @RequestParam(required = false) String sort) {
        return Result.OK(videoAppService.list(spaceId, pageNo, pageSize, sort));
    }

    @Operation(summary = "视频详情")
    @GetMapping("/{id}")
    public Result<VideoListVo> detail(@PathVariable String id,
                                      @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.OK(videoAppService.detail(id, authorization));
    }

    @AutoLog(value = "App视频-投稿")
    @Operation(summary = "前台 UP 主上传视频")
    @PostMapping("/submit")
    public Result<VideoListVo> submit(@RequestHeader("Authorization") String authorization,
                                      @RequestBody VideoSubmitDTO dto) {
        return Result.OK(videoAppService.submit(authorization, dto));
    }

    @AutoLog(value = "App视频-收藏")
    @Operation(summary = "收藏/取消收藏视频")
    @PostMapping("/{id}/favorite")
    public Result<VideoToggleVo> favorite(@PathVariable String id,
                                          @RequestHeader("Authorization") String authorization) {
        return Result.OK(videoSocialService.toggleFavorite(id, authorization));
    }

    @AutoLog(value = "App视频-关注")
    @Operation(summary = "关注/取消关注 UP 主")
    @PostMapping("/{id}/follow")
    public Result<VideoToggleVo> follow(@PathVariable String id,
                                        @RequestHeader("Authorization") String authorization) {
        return Result.OK(videoSocialService.toggleFollow(id, authorization));
    }

    @AutoLog(value = "App视频-点赞点踩")
    @Operation(summary = "视频点赞/点踩/取消")
    @PostMapping("/{id}/vote")
    public Result<VideoVoteVo> vote(@PathVariable String id,
                                    @RequestHeader("Authorization") String authorization,
                                    @RequestBody VideoVoteDTO dto) {
        return Result.OK(videoSocialService.voteVideo(id, authorization, dto));
    }

    @AutoLog(value = "App视频-评论列表")
    @Operation(summary = "视频评论列表（多级）")
    @GetMapping("/{id}/comments")
    public Result<List<VideoCommentVo>> comments(@PathVariable String id,
                                                 @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.OK(videoSocialService.listComments(id, authorization));
    }

    @AutoLog(value = "App视频-发表评论")
    @Operation(summary = "发表视频评论/回复")
    @PostMapping("/{id}/comments")
    public Result<VideoCommentVo> postComment(@PathVariable String id,
                                              @RequestHeader("Authorization") String authorization,
                                              @RequestBody VideoCommentPostDTO dto) {
        return Result.OK(videoSocialService.postComment(id, authorization, dto));
    }

    @AutoLog(value = "App视频-评论点赞")
    @Operation(summary = "视频评论点赞/点踩/取消")
    @PostMapping("/comments/vote")
    public Result<VideoCommentVoteVo> voteComment(@RequestHeader("Authorization") String authorization,
                                                  @RequestBody VideoCommentVoteDTO dto) {
        return Result.OK(videoSocialService.voteComment(authorization, dto));
    }

    @AutoLog(value = "App视频-删评论")
    @Operation(summary = "删除自己的视频评论")
    @PostMapping("/comments/{id}/delete")
    public Result<String> deleteComment(@RequestHeader("Authorization") String authorization,
                                        @PathVariable String id) {
        videoSocialService.deleteOwn(authorization, id);
        return Result.OK("ok");
    }
}
