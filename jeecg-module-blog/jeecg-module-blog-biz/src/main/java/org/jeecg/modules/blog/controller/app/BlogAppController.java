package org.jeecg.modules.blog.controller.app;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.blog.dto.BlogCommentPostDTO;
import org.jeecg.modules.blog.dto.BlogCommentVoteDTO;
import org.jeecg.modules.blog.dto.BlogSubmitDTO;
import org.jeecg.modules.blog.service.BlogAppService;
import org.jeecg.modules.blog.service.BlogCommentAppService;
import org.jeecg.modules.blog.vo.BlogArticleDetailVo;
import org.jeecg.modules.blog.vo.BlogArticleListVo;
import org.jeecg.modules.blog.vo.BlogCategoryVo;
import org.jeecg.modules.blog.vo.BlogCommentVo;
import org.jeecg.modules.blog.vo.BlogCommentVoteVo;
import org.jeecg.modules.blog.vo.BlogToggleVo;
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
@Tag(name = "码上Offer-专栏")
@RestController
@RequestMapping("/api/blog")
@RequiredArgsConstructor
public class BlogAppController {

    private final BlogAppService blogAppService;
    private final BlogCommentAppService commentAppService;

    @AutoLog(value = "App专栏-分类")
    @Operation(summary = "专栏分类")
    @GetMapping("/categories")
    public Result<List<BlogCategoryVo>> categories() {
        return Result.OK(blogAppService.categories());
    }

    @AutoLog(value = "App专栏-文章列表")
    @Operation(summary = "专栏文章列表")
    @GetMapping("/articles")
    public Result<IPage<BlogArticleListVo>> articles(@RequestParam(required = false) String categoryId,
                                                     @RequestParam(required = false) String q,
                                                     @RequestParam(defaultValue = "1") Integer pageNo,
                                                     @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.OK(blogAppService.articles(categoryId, q, pageNo, pageSize));
    }

    @AutoLog(value = "App专栏-文章详情")
    @Operation(summary = "专栏文章详情")
    @GetMapping("/articles/{id}")
    public Result<BlogArticleDetailVo> detail(@PathVariable String id,
                                              @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.OK(blogAppService.detail(id, authorization));
    }

    @AutoLog(value = "App专栏-点赞")
    @Operation(summary = "点赞/取消点赞")
    @PostMapping("/articles/{id}/like")
    public Result<BlogToggleVo> like(@PathVariable String id,
                                     @RequestHeader("Authorization") String authorization) {
        return Result.OK(blogAppService.toggleLike(id, authorization));
    }

    @AutoLog(value = "App专栏-收藏")
    @Operation(summary = "收藏/取消收藏")
    @PostMapping("/articles/{id}/favorite")
    public Result<BlogToggleVo> favorite(@PathVariable String id,
                                         @RequestHeader("Authorization") String authorization) {
        return Result.OK(blogAppService.toggleFavorite(id, authorization));
    }

    @AutoLog(value = "App专栏-收藏列表")
    @Operation(summary = "我收藏的专栏")
    @GetMapping("/favorites")
    public Result<List<BlogArticleListVo>> favorites(@RequestHeader("Authorization") String authorization) {
        log.info("blog favorites");
        return Result.OK(blogAppService.listFavorites(authorization));
    }

    @AutoLog(value = "App专栏-投稿")
    @Operation(summary = "用户投稿专栏（人工审核）")
    @PostMapping("/articles")
    public Result<BlogArticleDetailVo> submit(@RequestHeader("Authorization") String authorization,
                                             @RequestBody BlogSubmitDTO dto,
                                             HttpServletRequest request) {
        return Result.OK(blogAppService.submit(authorization, dto, IpUtils.getIpAddr(request)));
    }

    @AutoLog(value = "App专栏-我的投稿")
    @Operation(summary = "我投稿的专栏")
    @GetMapping("/mine")
    public Result<IPage<BlogArticleListVo>> mine(@RequestHeader("Authorization") String authorization,
                                                @RequestParam(defaultValue = "1") Integer pageNo,
                                                @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.OK(blogAppService.mine(authorization, pageNo, pageSize));
    }

    @AutoLog(value = "App专栏-我的投稿详情")
    @Operation(summary = "我投稿的专栏详情")
    @GetMapping("/mine/{id}")
    public Result<BlogArticleDetailVo> mineDetail(@RequestHeader("Authorization") String authorization,
                                                 @PathVariable String id) {
        return Result.OK(blogAppService.mineDetail(authorization, id));
    }

    @AutoLog(value = "App专栏-删除投稿")
    @Operation(summary = "删除自己的待审核/驳回专栏")
    @PostMapping("/articles/{id}/delete")
    public Result<String> deleteOwn(@RequestHeader("Authorization") String authorization, @PathVariable String id) {
        blogAppService.deleteOwn(authorization, id);
        return Result.OK("ok");
    }

    @AutoLog(value = "App专栏-积分解锁")
    @Operation(summary = "积分付费解锁专栏全文")
    @PostMapping("/articles/{id}/unlock")
    public Result<BlogArticleDetailVo> unlock(@RequestHeader("Authorization") String authorization,
                                              @PathVariable String id) {
        return Result.OK(blogAppService.unlock(id, authorization));
    }

    @AutoLog(value = "App专栏-评论列表")
    @Operation(summary = "专栏评论列表")
    @GetMapping("/articles/{id}/comments")
    public Result<List<BlogCommentVo>> comments(@PathVariable String id,
                                                @RequestHeader(value = "Authorization", required = false) String authorization) {
        List<BlogCommentVo> list = commentAppService.list(id, authorization);
        log.info("专栏评论查询 article={} size={}", id, list.size());
        return Result.OK(list);
    }

    @AutoLog(value = "App专栏-发表评论")
    @Operation(summary = "发表专栏评论")
    @PostMapping("/articles/{id}/comments")
    public Result<BlogCommentVo> postComment(@PathVariable String id,
                                             @RequestHeader("Authorization") String authorization,
                                             @RequestBody BlogCommentPostDTO dto,
                                             HttpServletRequest request) {
        return Result.OK(commentAppService.post(id, authorization, dto, IpUtils.getIpAddr(request)));
    }

    @AutoLog(value = "App专栏-评论点赞")
    @Operation(summary = "专栏评论点赞/踩")
    @PostMapping("/comments/vote")
    public Result<BlogCommentVoteVo> voteComment(@RequestHeader("Authorization") String authorization,
                                                 @RequestBody BlogCommentVoteDTO dto) {
        return Result.OK(commentAppService.vote(authorization, dto));
    }

    @AutoLog(value = "App专栏-删评论")
    @Operation(summary = "删除自己的专栏评论")
    @PostMapping("/comments/{id}/delete")
    public Result<String> deleteOwnComment(@RequestHeader("Authorization") String authorization, @PathVariable String id) {
        commentAppService.deleteOwn(authorization, id);
        return Result.OK("ok");
    }
}
