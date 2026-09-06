package org.jeecg.modules.blog.controller.app;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.blog.dto.BlogCommentPostDTO;
import org.jeecg.modules.blog.dto.BlogCommentVoteDTO;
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

    @Operation(summary = "专栏分类")
    @GetMapping("/categories")
    public Result<List<BlogCategoryVo>> categories() {
        return Result.OK(blogAppService.categories());
    }

    @Operation(summary = "专栏文章列表")
    @GetMapping("/articles")
    public Result<IPage<BlogArticleListVo>> articles(@RequestParam(required = false) String categoryId,
                                                     @RequestParam(required = false) String q,
                                                     @RequestParam(defaultValue = "1") Integer pageNo,
                                                     @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.OK(blogAppService.articles(categoryId, q, pageNo, pageSize));
    }

    @Operation(summary = "专栏文章详情")
    @GetMapping("/articles/{id}")
    public Result<BlogArticleDetailVo> detail(@PathVariable String id,
                                              @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.OK(blogAppService.detail(id, authorization));
    }

    @Operation(summary = "点赞/取消点赞")
    @PostMapping("/articles/{id}/like")
    public Result<BlogToggleVo> like(@PathVariable String id,
                                     @RequestHeader("Authorization") String authorization) {
        return Result.OK(blogAppService.toggleLike(id, authorization));
    }

    @Operation(summary = "收藏/取消收藏")
    @PostMapping("/articles/{id}/favorite")
    public Result<BlogToggleVo> favorite(@PathVariable String id,
                                         @RequestHeader("Authorization") String authorization) {
        return Result.OK(blogAppService.toggleFavorite(id, authorization));
    }

    @Operation(summary = "我收藏的专栏")
    @GetMapping("/favorites")
    public Result<List<BlogArticleListVo>> favorites(@RequestHeader("Authorization") String authorization) {
        log.info("blog favorites");
        return Result.OK(blogAppService.listFavorites(authorization));
    }

    @Operation(summary = "专栏评论列表")
    @GetMapping("/articles/{id}/comments")
    public Result<List<BlogCommentVo>> comments(@PathVariable String id,
                                                @RequestHeader(value = "Authorization", required = false) String authorization) {
        List<BlogCommentVo> list = commentAppService.list(id, authorization);
        log.info("专栏评论查询 article={} size={}", id, list.size());
        return Result.OK(list);
    }

    @Operation(summary = "发表专栏评论")
    @PostMapping("/articles/{id}/comments")
    public Result<BlogCommentVo> postComment(@PathVariable String id,
                                             @RequestHeader("Authorization") String authorization,
                                             @RequestBody BlogCommentPostDTO dto,
                                             HttpServletRequest request) {
        return Result.OK(commentAppService.post(id, authorization, dto, IpUtils.getIpAddr(request)));
    }

    @Operation(summary = "专栏评论点赞/踩")
    @PostMapping("/comments/vote")
    public Result<BlogCommentVoteVo> voteComment(@RequestHeader("Authorization") String authorization,
                                                 @RequestBody BlogCommentVoteDTO dto) {
        return Result.OK(commentAppService.vote(authorization, dto));
    }

    @Operation(summary = "删除自己的专栏评论")
    @PostMapping("/comments/{id}/delete")
    public Result<String> deleteOwnComment(@RequestHeader("Authorization") String authorization, @PathVariable String id) {
        commentAppService.deleteOwn(authorization, id);
        return Result.OK("ok");
    }
}
