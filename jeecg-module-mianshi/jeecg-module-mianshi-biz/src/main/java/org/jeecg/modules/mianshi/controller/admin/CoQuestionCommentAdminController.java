package org.jeecg.modules.mianshi.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.mianshi.entity.CoQuestionComment;
import org.jeecg.modules.mianshi.service.CoQuestionCommentService;
import org.jeecg.modules.mianshi.vo.CommentAdminDetailVo;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-题目评论")
@RestController
@RequestMapping("/mianshi/comment")
public class CoQuestionCommentAdminController extends JeecgController<CoQuestionComment, CoQuestionCommentService> {

    @Operation(summary = "题目评论-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoQuestionComment>> list(CoQuestionComment query,
                                                 @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                 @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                 HttpServletRequest req) {
        QueryWrapper<CoQuestionComment> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        IPage<CoQuestionComment> page = service.pageAdminTree(qw, pageNo, pageSize);
        return Result.OK(page);
    }

    @AutoLog(value = "题目评论-删除")
    @Operation(summary = "题目评论-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.deleteWithReplies(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "题目评论-批量删除")
    @Operation(summary = "题目评论-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        for (String id : ids.split(",")) {
            service.deleteWithReplies(id.trim());
        }
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "题目评论-详情")
    @GetMapping("/queryById")
    public Result<CommentAdminDetailVo> queryById(@RequestParam String id) {
        CommentAdminDetailVo detail = service.getAdminDetail(id);
        if (detail == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(detail);
    }
}
