package org.jeecg.modules.forum.controller.app;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.forum.dto.ForumPostCreateDTO;
import org.jeecg.modules.forum.dto.ForumReplyCreateDTO;
import org.jeecg.modules.forum.service.ForumAppService;
import org.jeecg.modules.forum.vo.ForumCategoryVo;
import org.jeecg.modules.forum.vo.ForumPostDetailVo;
import org.jeecg.modules.forum.vo.ForumPostListVo;
import org.jeecg.modules.forum.vo.ForumReplyVo;
import org.jeecg.modules.forum.vo.ForumToggleVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.jeecg.common.util.IpUtils;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

@Slf4j
@Tag(name = "码上Offer-广场")
@RestController
@RequestMapping("/api/forum")
@RequiredArgsConstructor
public class ForumAppController {

    private final ForumAppService forumAppService;

    @AutoLog(value = "App广场-分类")
    @Operation(summary = "广场分类")
    @GetMapping("/categories")
    public Result<List<ForumCategoryVo>> categories() {
        return Result.OK(forumAppService.categories());
    }

    @AutoLog(value = "App广场-主帖列表")
    @Operation(summary = "广场主帖列表")
    @GetMapping("/posts")
    public Result<IPage<ForumPostListVo>> posts(@RequestParam(required = false) String categoryId,
                                                @RequestParam(defaultValue = "1") Integer pageNo,
                                                @RequestParam(defaultValue = "20") Integer pageSize,
                                                @RequestParam(required = false) String sort,
                                                @RequestParam(required = false) String keyword,
                                                @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.info("forum posts categoryId={} sort={} keyword={} pageNo={}", categoryId, sort, keyword, pageNo);
        return Result.OK(forumAppService.posts(categoryId, pageNo, pageSize, sort, keyword, authorization));
    }

    @AutoLog(value = "App广场-主帖详情")
    @Operation(summary = "广场主帖详情")
    @GetMapping("/posts/{id}")
    public Result<ForumPostDetailVo> detail(@PathVariable String id, @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.OK(forumAppService.detail(id, authorization));
    }

    @AutoLog(value = "App广场-发主帖")
    @Operation(summary = "发主帖")
    @PostMapping("/posts")
    public Result<ForumPostDetailVo> createPost(@RequestHeader("Authorization") String authorization,
                                                @RequestBody ForumPostCreateDTO dto,
                                                HttpServletRequest request) {
        return Result.OK(forumAppService.createPost(authorization, dto, IpUtils.getIpAddr(request)));
    }

    @AutoLog(value = "App广场-删主帖")
    @Operation(summary = "删除自己的主帖")
    @PostMapping("/posts/{id}/delete")
    public Result<String> deletePost(@RequestHeader("Authorization") String authorization, @PathVariable String id) {
        forumAppService.deleteOwnPost(authorization, id);
        return Result.OK("ok");
    }

    @AutoLog(value = "App广场-回帖")
    @Operation(summary = "回帖")
    @PostMapping("/replies")
    public Result<ForumReplyVo> createReply(@RequestHeader("Authorization") String authorization,
                                            @RequestBody ForumReplyCreateDTO dto,
                                            HttpServletRequest request) {
        return Result.OK(forumAppService.createReply(authorization, dto, IpUtils.getIpAddr(request)));
    }

    @AutoLog(value = "App广场-删回帖")
    @Operation(summary = "删除自己的回帖")
    @PostMapping("/replies/{id}/delete")
    public Result<String> deleteReply(@RequestHeader("Authorization") String authorization, @PathVariable String id) {
        forumAppService.deleteOwnReply(authorization, id);
        return Result.OK("ok");
    }

    @AutoLog(value = "App广场-点赞")
    @Operation(summary = "点赞主帖或回帖")
    @PostMapping("/like")
    public Result<ForumToggleVo> like(@RequestHeader("Authorization") String authorization,
                                      @RequestParam String targetType, @RequestParam String targetId) {
        return Result.OK(forumAppService.toggleLike(authorization, targetType, targetId));
    }

    @AutoLog(value = "App广场-收藏")
    @Operation(summary = "收藏/取消收藏主帖")
    @PostMapping("/posts/{id}/favorite")
    public Result<ForumToggleVo> favorite(@RequestHeader("Authorization") String authorization, @PathVariable String id) {
        return Result.OK(forumAppService.toggleFavorite(authorization, id));
    }

    @AutoLog(value = "App广场-收藏列表")
    @Operation(summary = "我收藏的广场帖")
    @GetMapping("/favorites")
    public Result<List<ForumPostListVo>> favorites(@RequestHeader("Authorization") String authorization) {
        log.info("forum favorites");
        return Result.OK(forumAppService.listFavorites(authorization));
    }
}
