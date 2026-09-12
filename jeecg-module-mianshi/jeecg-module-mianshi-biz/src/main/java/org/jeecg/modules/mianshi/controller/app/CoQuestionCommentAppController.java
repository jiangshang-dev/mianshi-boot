package org.jeecg.modules.mianshi.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.service.CoQuestionCommentService;
import org.jeecg.modules.mianshi.vo.CommentAppVo;
import org.jeecg.modules.mianshi.vo.CommentPostRequest;
import org.jeecg.modules.mianshi.vo.CommentVoteRequest;
import org.jeecg.modules.mianshi.vo.CommentVoteResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.jeecg.common.util.IpUtils;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CoQuestionCommentAppController {

    private final CoQuestionCommentService commentService;

    @AutoLog(value = "App题目评论列表")

    @Operation(summary = "题目评论列表")
    @GetMapping
    public Result<List<CommentAppVo>> list(@RequestParam String questionId,
                                           @RequestParam(required = false) String userId) {
        if (StringUtils.isBlank(questionId)) {
            return Result.error("题目不能为空");
        }
        return Result.OK(commentService.listForApp(questionId, userId));
    }

    @AutoLog(value = "App发表题目评论")

    @Operation(summary = "发表题目评论")
    @PostMapping
    public Result<CommentAppVo> post(@RequestBody CommentPostRequest req, HttpServletRequest request) {
        try {
            return Result.OK(commentService.post(req, IpUtils.getIpAddr(request)));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }

    @AutoLog(value = "App题目评论点赞/踩")

    @Operation(summary = "题目评论点赞/踩")
    @PostMapping("/vote")
    public Result<CommentVoteResult> vote(@RequestBody CommentVoteRequest req) {
        try {
            return Result.OK(commentService.vote(req));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }

    @AutoLog(value = "App删除题目评论")

    @Operation(summary = "删除自己的题目评论")
    @PostMapping("/{id}/delete")
    public Result<String> delete(@PathVariable String id, @RequestParam String userId) {
        try {
            commentService.deleteByUser(id, userId);
            return Result.OK("ok");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }
}
