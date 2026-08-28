package org.jeecg.modules.mianshi.controller.app;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.service.CoQuestionCommentService;
import org.jeecg.modules.mianshi.vo.CommentAppVo;
import org.jeecg.modules.mianshi.vo.CommentPostRequest;
import org.jeecg.modules.mianshi.vo.CommentVoteRequest;
import org.jeecg.modules.mianshi.vo.CommentVoteResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CoQuestionCommentAppController {

    private final CoQuestionCommentService commentService;

    @GetMapping
    public Result<List<CommentAppVo>> list(@RequestParam String questionId,
                                           @RequestParam(required = false) String userId) {
        if (StringUtils.isBlank(questionId)) {
            return Result.error("题目不能为空");
        }
        return Result.OK(commentService.listForApp(questionId, userId));
    }

    @PostMapping
    public Result<CommentAppVo> post(@RequestBody CommentPostRequest req) {
        try {
            return Result.OK(commentService.post(req));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/vote")
    public Result<CommentVoteResult> vote(@RequestBody CommentVoteRequest req) {
        try {
            return Result.OK(commentService.vote(req));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }
}
